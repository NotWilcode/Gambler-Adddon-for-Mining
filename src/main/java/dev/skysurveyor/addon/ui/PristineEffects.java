package dev.skysurveyor.addon.ui;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Random;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import dev.skysurveyor.addon.SurveyorBridge;
import dev.skysurveyor.addon.ui.PristinePopupSettings.Effect;

/**
 * Everything that happens around a Pristine proc besides the popup itself: combo, sounds, particles,
 * toast feed, banners, screen flash/shake, personal bests and milestones. All state is client-thread only.
 */
public final class PristineEffects {
	private static final Logger LOGGER = LoggerFactory.getLogger("surveyor-addon");
	private static final String RECORDS_FILE = "surveyor-addon-records.properties";
	private static final int GOLD = 0xFFFFC84A;
	private static final long MIN_RATE_SESSION_MILLIS = 30 * 60_000L;
	private static final long SAVE_INTERVAL_MILLIS = 5_000;
	private static final int MAX_PARTICLES = 500;
	private static final int MAX_CUES = 64;
	private static final int MAX_TOASTS = 6;
	private static final long TOAST_MILLIS = 3_500;
	private static final long TOAST_MERGE_MILLIS = 2_500;
	private static final long TOAST_ROLL_MILLIS = 280;
	private static final long RECORD_BANNER_MILLIS = 2_600;
	private static final long MILESTONE_BANNER_MILLIS = 4_000;
	private static final long GRAND_BANNER_MILLIS = 7_000;
	private static final float GRAVITY = 220f;
	private static final String[] ROLL_GEMS = { "Ruby", "Amber", "Topaz", "Jade", "Sapphire", "Amethyst", "Jasper",
			"Opal", "Aquamarine", "Citrine", "Onyx", "Peridot" };
	private static final Random RANDOM = new Random();

	private static final PristineCombo COMBO = new PristineCombo();
	private static final List<Particle> PARTICLES = new ArrayList<>();
	private static final List<Toast> TOASTS = new ArrayList<>();
	private static final List<Cue> CUES = new ArrayList<>();
	private static final Deque<BannerSpec> BANNER_QUEUE = new ArrayDeque<>();

	private static PristineRecords records = new PristineRecords();
	private static ActiveBanner activeBanner;
	private static long sessionStart;
	private static long lastSample;
	private static long lastSave;
	private static long lastParticleStep;
	private static boolean dirty;
	private static boolean coinSourceOk = true;
	private static double reachedCoin = -1;
	private static long rateStart = -1;
	private static double rateBaseProfit;
	private static double lastProfit;
	private static boolean coinRateAnnounced;
	private static boolean comboRecordShown;
	private static long comboBumpAt = -10_000;
	private static float comboX;
	private static float comboY;
	private static float comboW;
	private static float comboH;
	private static long flashStart = -10_000;
	private static float flashStrength;
	private static long shakeStart = -10_000;
	private static long shakeMillis = 1;
	private static float shakeAmplitude;

	private static final class Particle {
		float x;
		float y;
		float vx;
		float vy;
		int color;
		long born;
		int life;
		int size;
		boolean sparkle;
	}

	private static final class Toast {
		String gemstone;
		long amount;
		PristineTier tier;
		long bornAt;
		long lastAt;
		long rollAt;
		int seed;
	}

	private record Cue(long at, SoundEvent sound, float pitch, float volume) {
	}

	public record BannerSpec(String key, String title, String subtitle, int color, boolean milestone, long millis,
			boolean grand) {
		public BannerSpec(String key, String title, String subtitle, int color, boolean milestone, long millis) {
			this(key, title, subtitle, color, milestone, millis, false);
		}
	}

	private static final class ActiveBanner {
		final BannerSpec spec;
		final long startedAt;
		long nextFirework;

		ActiveBanner(BannerSpec spec, long startedAt) {
			this.spec = spec;
			this.startedAt = startedAt;
			this.nextFirework = startedAt + 150;
		}
	}

	private PristineEffects() {
	}

	// ---- lifecycle -------------------------------------------------------------------------------------------

	public static void init() {
		sessionStart = nowMillis();
		Path file = recordsFile();
		if (!Files.exists(file)) return;
		try {
			records = PristineRecords.load(file);
		} catch (IOException exception) {
			LOGGER.error("Could not load Pristine records from {}", file, exception);
		}
	}

	public static void flush() {
		if (dirty) save();
	}

	static PristineRecords records() {
		return records;
	}

	static long nowMillis() {
		return System.nanoTime() / 1_000_000L;
	}

	private static Path recordsFile() {
		return FabricLoader.getInstance().getConfigDir().resolve(RECORDS_FILE);
	}

	private static void save() {
		Path file = recordsFile();
		try {
			records.save(file);
			dirty = false;
		} catch (IOException exception) {
			LOGGER.error("Could not save Pristine records to {}", file, exception);
			dirty = false; // don't retry every frame; the next proc marks it dirty again
		}
		lastSave = nowMillis();
	}

	/** Drops everything already in flight, so switching to Zen mode goes quiet at once. */
	static void calm() {
		PARTICLES.clear();
		TOASTS.clear();
		CUES.clear();
		BANNER_QUEUE.clear();
		activeBanner = null;
		comboW = 0;
	}

	// ---- proc entry point ------------------------------------------------------------------------------------

	static void onProc(String gemstone, int amount, PristineTier tier, float centerX, float centerY, boolean preview) {
		long now = nowMillis();
		int combo = COMBO.hit(now);
		COMBO.triggerBonus(combo, now);
		comboBumpAt = now;
		if (combo == 1) comboRecordShown = false;

		playProcSounds(tier, combo, now);
		if (PristinePopupSettings.isOn(Effect.FLASH) && tier.flash > 0) triggerFlash(tier.flash, now);
		if (PristinePopupSettings.isOn(Effect.SHAKE) && tier.shake > 0) triggerShake(tier.shake, 450, now);
		spawnParticles(centerX, centerY, centerX, centerY, tier.particles + Math.min(combo, 10) * 2,
				PristineRewardPopups.gemstoneColor(gemstone), tier.rainbow(), 1.0f + tier.ordinal() * 0.3f, now);
		if (PristinePopupSettings.isOn(Effect.TOASTS)) addToast(gemstone, amount, tier, now);
		if (preview) return;

		boolean newProc = records.offerProc(gemstone, amount);
		boolean newCombo = records.offerCombo(combo);
		long total = records.recordPristine();
		dirty = true;

		if (PristinePopupSettings.isOn(Effect.RECORDS)) {
			if (newProc) {
				enqueue(new BannerSpec("record:proc", "NEW RECORD!",
						"Biggest proc: " + gemstone + " x" + format(amount), GOLD, false, RECORD_BANNER_MILLIS));
			}
			if (newCombo && !comboRecordShown) {
				comboRecordShown = true;
				enqueue(new BannerSpec("record:combo", "NEW RECORD!", "Best combo: x" + combo, GOLD, false,
						RECORD_BANNER_MILLIS));
			}
		}
		if (PristinePopupSettings.isOn(Effect.MILESTONES)) {
			PristineMilestones.Milestone milestone = PristineMilestones.pristine(total - 1, total);
			if (milestone != null) enqueueMilestone("milestone:pristine:" + total, milestone);
		}
	}

	static void previewMilestone() {
		enqueueMilestone("preview", PristineMilestones.forCoins(PristineMilestones.MILLION));
	}

	static void previewGrandMilestone() {
		enqueueMilestone("preview:grand", PristineMilestones.pristine(499, 500));
	}

	// ---- per-frame update --------------------------------------------------------------------------------------

	static void tick(long now) {
		playDueCues(now);
		MiningEffects.onFrame(now);
		int ended = COMBO.takeExpired(now);
		if (ended >= 2) shatterCombo(ended, now);
		if (now - lastSample >= 1_000) {
			lastSample = now;
			sampleCoins(now);
		}
		if (dirty && now - lastSave >= SAVE_INTERVAL_MILLIS) save();
	}

	private static Double readSessionProfit() {
		if (!coinSourceOk) return null;
		try {
			return SurveyorBridge.sessionProfit();
		} catch (RuntimeException | LinkageError exception) {
			coinSourceOk = false;
			LOGGER.warn("Could not read session coins from Surveyor; coin milestones and coins/hour are off", exception);
			return null;
		}
	}

	private static void sampleCoins(long now) {
		Double profit = readSessionProfit();
		if (profit == null || !Double.isFinite(profit)) return;

		double milestone = PristineMilestones.coinMilestone(profit);
		if (reachedCoin < 0) {
			reachedCoin = milestone; // first reading: don't celebrate coins earned before we started watching
		} else if (milestone > reachedCoin) {
			reachedCoin = milestone;
			if (PristinePopupSettings.isOn(Effect.MILESTONES)) {
				enqueueMilestone("milestone:coins:" + milestone, PristineMilestones.forCoins(milestone));
			}
		}

		// Measure the rate only over time we actually watched the coin counter. The clock restarts when Surveyor's
		// session resets (profit drops), and a session that was already running when we first looked only counts
		// what was earned since, so neither can inflate the rate.
		if (rateStart < 0 || profit < lastProfit - 0.5) {
			rateStart = now;
			rateBaseProfit = profit;
		}
		lastProfit = profit;
		long sessionMillis = now - rateStart;
		double earned = profit - rateBaseProfit;
		if (sessionMillis < MIN_RATE_SESSION_MILLIS || earned <= 0) return;
		double perHour = earned / (sessionMillis / 3_600_000d);
		double before = records.bestCoinsPerHour();
		boolean beaten = records.offerCoinsPerHour(perHour);
		if (records.bestCoinsPerHour() != before) dirty = true;
		if (beaten && !coinRateAnnounced && PristinePopupSettings.isOn(Effect.RECORDS)) {
			coinRateAnnounced = true;
			enqueue(new BannerSpec("record:rate", "NEW RECORD!",
					"Best coins/hour: " + PristineMilestones.compact(perHour), GOLD, false, RECORD_BANNER_MILLIS));
		}
	}

	// ---- sounds ------------------------------------------------------------------------------------------------

	private static void play(SoundEvent sound, float pitch, float volume) {
		float clamped = Math.max(0.5f, Math.min(2.0f, pitch));
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, clamped, volume));
	}

	private static void schedule(long at, SoundEvent sound, float pitch, float volume) {
		if (CUES.size() < MAX_CUES) CUES.add(new Cue(at, sound, pitch, volume));
	}

	private static void playDueCues(long now) {
		for (int i = CUES.size() - 1; i >= 0; i--) {
			Cue cue = CUES.get(i);
			if (cue.at() > now) continue;
			CUES.remove(i);
			play(cue.sound(), cue.pitch(), cue.volume());
		}
	}

	private static void playProcSounds(PristineTier tier, int combo, long now) {
		if (!PristinePopupSettings.isOn(Effect.SOUNDS)) return;
		float pitch = PristineCombo.pitch(combo);
		play(SoundEvents.NOTE_BLOCK_PLING.value(), pitch, 0.8f);
		switch (tier) {
			case UNCOMMON -> schedule(now + 80, SoundEvents.NOTE_BLOCK_CHIME.value(), pitch * 1.5f, 0.7f);
			case GREAT -> fanfare(now, new float[] { 0.9f, 1.13f, 1.35f }, 70, false);
			case JACKPOT -> fanfare(now, new float[] { 0.85f, 1.07f, 1.27f, 1.7f, 2.0f }, 80, true);
			default -> {
			}
		}
	}

	private static void fanfare(long now, float[] pitches, long gap, boolean finale) {
		for (int i = 0; i < pitches.length; i++) {
			long at = now + 90 + i * gap;
			schedule(at, SoundEvents.NOTE_BLOCK_CHIME.value(), pitches[i], 0.9f);
			schedule(at, SoundEvents.NOTE_BLOCK_BIT.value(), pitches[i] * 0.5f, 0.5f);
		}
		if (finale) schedule(now + 90 + pitches.length * gap, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 0.6f);
	}

	// ---- flash / vignette / shake --------------------------------------------------------------------------------

	static void triggerFlash(float strength, long now) {
		if (PristineMotion.flash(now - flashStart, flashStrength) < strength) {
			flashStart = now;
			flashStrength = strength;
		}
	}

	static void triggerShake(float amplitude, long millis, long now) {
		long elapsed = now - shakeStart;
		float current = elapsed < shakeMillis ? shakeAmplitude * (1f - elapsed / (float) shakeMillis) : 0f;
		if (amplitude >= current) {
			shakeStart = now;
			shakeAmplitude = amplitude;
			shakeMillis = Math.max(1, millis);
		}
	}

	static float[] shakeOffset(long now) {
		long elapsed = now - shakeStart;
		if (!PristinePopupSettings.isOn(Effect.SHAKE) || elapsed < 0 || elapsed >= shakeMillis) {
			return new float[] { 0f, 0f };
		}
		float decay = 1f - elapsed / (float) shakeMillis;
		return new float[] { (float) Math.sin(now * 0.05) * shakeAmplitude * decay,
				(float) Math.cos(now * 0.07 + 1.0) * shakeAmplitude * decay };
	}

	static void drawVignette(GuiGraphicsExtractor graphics, long now) {
		if (!PristinePopupSettings.isOn(Effect.FLASH)) return;
		float level = PristineMotion.flash(now - flashStart, flashStrength);
		if (level <= 0.01f) return;

		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		int layers = 14;
		int step = Math.max(2, Math.min(width, height) / 60);
		for (int i = 0; i < layers; i++) {
			float falloff = 1f - i / (float) layers;
			int alpha = (int) (level * 0x90 * falloff * falloff);
			if (alpha <= 0) continue;
			int color = ARGB.color(alpha, GOLD);
			int offset = i * step;
			graphics.fill(0, offset, width, offset + step, color);
			graphics.fill(0, height - offset - step, width, height - offset, color);
			graphics.fill(offset, offset + step, offset + step, height - offset - step, color);
			graphics.fill(width - offset - step, offset + step, width - offset, height - offset - step, color);
		}
		if (flashStrength >= 1f) {
			graphics.fill(0, 0, width, height, ARGB.color((int) (level * level * 36), 0xFFFFFFFF));
		}
	}

	// ---- particles -----------------------------------------------------------------------------------------------

	public static void spawnParticles(float x0, float y0, float x1, float y1, int count, int baseColor,
			boolean rainbow, float speed, long now) {
		if (!PristinePopupSettings.isOn(Effect.PARTICLES)) return;
		for (int i = 0; i < count; i++) {
			Particle particle = new Particle();
			particle.x = x0 + (x1 - x0) * RANDOM.nextFloat();
			particle.y = y0 + (y1 - y0) * RANDOM.nextFloat();
			double angle = RANDOM.nextDouble() * Math.PI * 2;
			float velocity = (60f + RANDOM.nextFloat() * 200f) * speed;
			particle.vx = (float) Math.cos(angle) * velocity;
			particle.vy = (float) Math.sin(angle) * velocity - 70f;
			particle.color = rainbow ? PristineMotion.hsv(RANDOM.nextFloat(), 0.7f, 1f)
					: PristineMotion.lerpColor(baseColor, 0xFFFFFFFF, RANDOM.nextFloat() * 0.55f);
			particle.born = now;
			particle.life = 600 + RANDOM.nextInt(800);
			particle.size = 1 + RANDOM.nextInt(3);
			particle.sparkle = RANDOM.nextFloat() < 0.3f;
			if (PARTICLES.size() >= MAX_PARTICLES) PARTICLES.remove(0);
			PARTICLES.add(particle);
		}
	}

	static void drawParticles(GuiGraphicsExtractor graphics, long now) {
		if (PARTICLES.isEmpty()) {
			lastParticleStep = now;
			return;
		}
		float dt = Math.min(0.05f, Math.max(0f, (now - lastParticleStep) / 1000f));
		lastParticleStep = now;
		float drag = (float) Math.pow(0.5, dt * 2.0);
		for (int i = PARTICLES.size() - 1; i >= 0; i--) {
			Particle particle = PARTICLES.get(i);
			long age = now - particle.born;
			if (age >= particle.life) {
				PARTICLES.remove(i);
				continue;
			}
			particle.vy += GRAVITY * dt;
			particle.vx *= drag;
			particle.vy *= drag;
			particle.x += particle.vx * dt;
			particle.y += particle.vy * dt;

			float fadeStart = particle.life * 0.6f;
			float fade = age < fadeStart ? 1f : 1f - (age - fadeStart) / (particle.life - fadeStart);
			int alpha = (int) (255 * fade);
			if (alpha <= 3) continue;
			int color = ARGB.color(alpha, particle.color);
			int x = Math.round(particle.x);
			int y = Math.round(particle.y);
			int size = particle.size;
			if (particle.sparkle) {
				graphics.fill(x - size, y, x + size + 1, y + 1, color);
				graphics.fill(x, y - size, x + 1, y + size + 1, color);
			} else {
				graphics.fill(x, y, x + size, y + Math.max(1, size - 1), color);
			}
		}
	}

	// ---- combo ---------------------------------------------------------------------------------------------------

	private static void shatterCombo(int ended, long now) {
		if (!PristinePopupSettings.isOn(Effect.COMBO) || comboW <= 0) return;
		spawnParticles(comboX, comboY, comboX + comboW, comboY + comboH, Math.min(90, 10 * ended),
				PristineCombo.color(ended), false, 0.8f, now);
		if (PristinePopupSettings.isOn(Effect.SOUNDS)) play(SoundEvents.GLASS_BREAK, 1.1f, 0.7f);
		comboW = 0;
	}

	static void drawCombo(GuiGraphicsExtractor graphics, Font font, long now) {
		int combo = COMBO.count(now);
		if (!PristinePopupSettings.isOn(Effect.COMBO) || combo < 2) return;
		if (!PristinePopupSettings.isGuiVisible(PristinePopupSettings.GuiPosition.COMBO)) {
			comboW = 0;
			return;
		}
		String text = "x" + combo + " COMBO!";
		float bump = 1f + 0.35f * Math.max(0f, 1f - (now - comboBumpAt) / 220f);
		float scale = 2f * PristineCombo.scale(combo) * bump;
		int color = ARGB.color(255, PristineCombo.color(combo));
		float jitter = combo >= 5 ? Math.min(2.5f, (combo - 4) * 0.35f) : 0f;
		float jx = jitter == 0f ? 0f : (RANDOM.nextFloat() - 0.5f) * 2f * jitter;
		float jy = jitter == 0f ? 0f : (RANDOM.nextFloat() - 0.5f) * 2f * jitter;

		float textWidth = font.width(text) * scale;
		float left = GuiLayout.COMBO_LEFT + PristinePopupSettings.comboOffsetX();
		float top = GuiLayout.comboTop(graphics.guiHeight()) + PristinePopupSettings.comboOffsetY();
		int sw = graphics.guiWidth();
		int sh = graphics.guiHeight();
		GuiLayout.push(graphics, PristinePopupSettings.GuiPosition.COMBO, font, sw, sh);
		PristineText.draw(graphics, font, text, left + textWidth / 2f + jx, top + jy, scale, color, 255,
				new PristineText.Style(combo >= 5, false, 0f), now);

		comboX = left;
		comboY = top;
		comboW = textWidth;
		comboH = font.lineHeight * scale;

		int barY = (int) (top + comboH + 4);
		int barWidth = Math.max(60, (int) textWidth);
		graphics.fill((int) left, barY, (int) left + barWidth, barY + 3, ARGB.color(160, 0xFF000000));
		graphics.fill((int) left, barY, (int) left + (int) (barWidth * COMBO.remaining(now)), barY + 3, color);
		GuiLayout.pop(graphics);

		// the shatter particles are spawned in screen space
		float size = PristinePopupSettings.guiScale(PristinePopupSettings.GuiPosition.COMBO);
		comboX = GuiLayout.screenX(PristinePopupSettings.GuiPosition.COMBO, font, sw, sh, comboX);
		comboY = GuiLayout.screenY(PristinePopupSettings.GuiPosition.COMBO, font, sw, sh, comboY);
		comboW *= size;
		comboH *= size;
	}

	// ---- toasts ----------------------------------------------------------------------------------------------------

	private static void addToast(String gemstone, int amount, PristineTier tier, long now) {
		for (Toast toast : TOASTS) {
			if (toast.gemstone.equals(gemstone) && now - toast.lastAt < TOAST_MERGE_MILLIS) {
				toast.amount += amount;
				toast.lastAt = now;
				toast.rollAt = now;
				if (tier.ordinal() > toast.tier.ordinal()) toast.tier = tier;
				return;
			}
		}
		Toast toast = new Toast();
		toast.gemstone = gemstone;
		toast.amount = amount;
		toast.tier = tier;
		toast.bornAt = now;
		toast.lastAt = now;
		toast.rollAt = now;
		toast.seed = RANDOM.nextInt(ROLL_GEMS.length);
		TOASTS.add(0, toast);
		while (TOASTS.size() > MAX_TOASTS) TOASTS.remove(TOASTS.size() - 1);
	}

	static void drawToasts(GuiGraphicsExtractor graphics, Font font, long now) {
		TOASTS.removeIf(toast -> now - toast.lastAt >= TOAST_MILLIS);
		if (!PristinePopupSettings.isOn(Effect.TOASTS)
				|| !PristinePopupSettings.isGuiVisible(PristinePopupSettings.GuiPosition.TOASTS)) return;

		int width = graphics.guiWidth();
		int boxHeight = font.lineHeight + 8;
		int baseY = GuiLayout.toastBaseY(graphics.guiHeight()) + PristinePopupSettings.toastOffsetY();
		boolean styled = PristinePopupSettings.isOn(Effect.RARITY);
		GuiLayout.push(graphics, PristinePopupSettings.GuiPosition.TOASTS, font, width, graphics.guiHeight());
		for (int i = 0; i < TOASTS.size(); i++) {
			Toast toast = TOASTS.get(i);
			long remaining = TOAST_MILLIS - (now - toast.lastAt);
			int alpha = remaining < 500 ? (int) (255 * remaining / 500) : 255;
			if (alpha < 8) continue;

			long rollAge = now - toast.rollAt;
			boolean rolling = rollAge < TOAST_ROLL_MILLIS;
			String name = rolling ? ROLL_GEMS[(int) ((rollAge / 45 + toast.seed) % ROLL_GEMS.length)] : toast.gemstone;
			String text = "+" + format(toast.amount) + " " + name;
			int boxWidth = font.width("+" + format(toast.amount) + " " + toast.gemstone) + 14;

			float slide = PristineMotion.clamp01((now - toast.bornAt) / 220f);
			slide = 1f - (1f - slide) * (1f - slide) * (1f - slide);
			int x = width - boxWidth - GuiLayout.TOAST_MARGIN + PristinePopupSettings.toastOffsetX()
					+ (int) ((1f - slide) * (boxWidth + 10));
			int y = baseY + i * (boxHeight + 3);
			int gemColor = PristineRewardPopups.gemstoneColor(toast.gemstone);

			graphics.fill(x, y, x + boxWidth, y + boxHeight, ARGB.color(alpha * 7 / 10, 0xFF10211B));
			graphics.fill(x, y, x + 2, y + boxHeight, ARGB.color(alpha, gemColor));
			graphics.outline(x, y, boxWidth, boxHeight, ARGB.color(alpha / 2, GOLD));

			int textColor;
			if (rolling) textColor = ARGB.color(alpha, 0xFF9AA79F);
			else if (styled && toast.tier.rainbow()) textColor = ARGB.color(alpha, PristineMotion.rainbow(now, i * 0.1f));
			else textColor = ARGB.color(alpha, gemColor);
			graphics.text(font, text, x + 7, y + 4, textColor, true);
		}
		GuiLayout.pop(graphics);
	}

	// ---- banners ---------------------------------------------------------------------------------------------------

	public static void enqueue(BannerSpec spec) {
		BANNER_QUEUE.removeIf(queued -> queued.key().equals(spec.key()));
		BANNER_QUEUE.addLast(spec);
		while (BANNER_QUEUE.size() > 4) BANNER_QUEUE.pollFirst();
	}

	private static void enqueueMilestone(String key, PristineMilestones.Milestone milestone) {
		enqueue(new BannerSpec(key, milestone.title(), milestone.subtitle(), GOLD, true,
				milestone.grand() ? GRAND_BANNER_MILLIS : MILESTONE_BANNER_MILLIS, milestone.grand()));
	}

	private static void startBanner(BannerSpec spec, long now) {
		activeBanner = new ActiveBanner(spec, now);
		if (spec.grand()) {
			triggerFlash(1.0f, now);
			triggerShake(8f, 1_400, now);
			if (PristinePopupSettings.isOn(Effect.SOUNDS)) {
				play(SoundEvents.PLAYER_LEVELUP, 0.8f, 1.0f);
				fanfare(now, new float[] { 0.85f, 1.07f, 1.27f, 1.7f, 2.0f }, 90, true);
				schedule(now + 600, SoundEvents.PLAYER_LEVELUP, 1.2f, 0.9f);
				schedule(now + 1_000, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.3f, 0.9f);
			}
			spawnParticles(graphicsCenterX(), graphicsCenterY(), graphicsCenterX(), graphicsCenterY(), 160, GOLD, true,
					2.4f, now);
		} else if (spec.milestone()) {
			triggerFlash(1.0f, now);
			triggerShake(4f, 600, now);
			if (PristinePopupSettings.isOn(Effect.SOUNDS)) play(SoundEvents.PLAYER_LEVELUP, 1.0f, 0.8f);
		} else if (PristinePopupSettings.isOn(Effect.SOUNDS)) {
			play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 0.8f);
		}
	}

	private static float graphicsCenterX() {
		return Minecraft.getInstance().getWindow().getGuiScaledWidth() / 2f;
	}

	private static float graphicsCenterY() {
		return Minecraft.getInstance().getWindow().getGuiScaledHeight() * 0.3f;
	}

	static void drawBanner(GuiGraphicsExtractor graphics, Font font, long now) {
		if (!PristinePopupSettings.isGuiVisible(PristinePopupSettings.GuiPosition.BANNER)) {
			// drop them, so old banners don't all pop up when it is switched back on
			BANNER_QUEUE.clear();
			activeBanner = null;
			return;
		}
		if (activeBanner != null && now - activeBanner.startedAt >= activeBanner.spec.millis()) activeBanner = null;
		if (activeBanner == null) {
			BannerSpec next = BANNER_QUEUE.pollFirst();
			if (next == null) return;
			startBanner(next, now);
		}

		BannerSpec spec = activeBanner.spec;
		long age = now - activeBanner.startedAt;
		long left = spec.millis() - age;
		int alpha = left < 400 ? (int) (255 * left / 400) : 255;
		if (alpha < 8) return;

		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		int centerX = width / 2 + PristinePopupSettings.bannerOffsetX();
		int y = GuiLayout.bannerTop(height) + PristinePopupSettings.bannerOffsetY();
		float titleScale = spec.grand() ? 5.5f : spec.milestone() ? 4.0f : 3.0f;
		float pop = PristineMotion.popScale(age);
		int titleHeight = (int) Math.ceil(font.lineHeight * titleScale);
		int bandBottom = y + titleHeight + 6 + (int) Math.ceil(font.lineHeight * 1.5f) + 8;

		// the dark band stays screen-wide at every size, so it is drawn outside the resize transform
		int bandTop = Math.round(GuiLayout.screenY(PristinePopupSettings.GuiPosition.BANNER, font, width, height, y - 8));
		int bandEnd = Math.round(
				GuiLayout.screenY(PristinePopupSettings.GuiPosition.BANNER, font, width, height, bandBottom));
		graphics.fill(0, bandTop, width, bandEnd, ARGB.color(alpha * 2 / 5, 0xFF000000));
		PristineText.Style style = new PristineText.Style(true, spec.milestone(), 0f);
		if (spec.grand()) graphics.fill(0, bandTop, width, bandEnd, ARGB.color(alpha / 5, PristineMotion.rainbow(now, 0f)));
		GuiLayout.push(graphics, PristinePopupSettings.GuiPosition.BANNER, font, width, height);
		PristineText.draw(graphics, font, spec.title(), centerX, y + titleHeight * (1f - pop) / 2f, titleScale * pop,
				ARGB.color(alpha, spec.color()), alpha, style, now);
		if (age > 200) {
			PristineText.draw(graphics, font, spec.subtitle(), centerX, y + titleHeight + 6, 1.5f,
					ARGB.color(alpha, 0xFFF4E6BE), alpha, PristineText.Style.PLAIN, now);
		}
		GuiLayout.pop(graphics);

		if (spec.milestone() && left > 700 && now >= activeBanner.nextFirework) {
			activeBanner.nextFirework = now + (spec.grand() ? 140 + RANDOM.nextInt(160) : 300 + RANDOM.nextInt(300));
			float fx = width * (0.15f + RANDOM.nextFloat() * 0.7f);
			float fy = height * (0.1f + RANDOM.nextFloat() * 0.35f);
			spawnParticles(fx, fy, fx, fy, spec.grand() ? 90 : 46, GOLD, true, spec.grand() ? 2.2f : 1.6f, now);
			if (PristinePopupSettings.isOn(Effect.SOUNDS)) {
				play(SoundEvents.FIREWORK_ROCKET_BLAST, 0.9f + RANDOM.nextFloat() * 0.2f, 0.6f);
				schedule(now + 150, SoundEvents.FIREWORK_ROCKET_TWINKLE, 1.0f, 0.5f);
			}
		}
	}

	// ---- helpers ---------------------------------------------------------------------------------------------------

	static String format(long value) {
		return String.format(Locale.ROOT, "%,d", value);
	}
}
