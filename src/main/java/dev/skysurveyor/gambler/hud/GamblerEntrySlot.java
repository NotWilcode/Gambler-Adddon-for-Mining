package dev.skysurveyor.gambler.hud;

import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;

import dev.skysurveyor.api.look.LookEntryContext;
import dev.skysurveyor.Surveyor;
import dev.skysurveyor.data.CorpseType;
import dev.skysurveyor.data.ShaftNames;
import dev.skysurveyor.detection.Corpse;
import dev.skysurveyor.hud.EntryShaft;
import dev.skysurveyor.hud.HudValue;
import dev.skysurveyor.hud.HudValue.Range;
import dev.skysurveyor.money.Coins;

public final class GamblerEntrySlot {
	private static final long TYPE_SPIN_MILLIS = 180;
	private static final long POST_ROLL_MILLIS = 1_000;
	private static final double COINS_PER_TOKEN_PILE = 100_000_000;
	private static final List<String> CORPSE_SYMBOLS = List.of("Lapis", "Umber", "Tungsten", "Vanguard", "None");
	private static final int CABINET = 0xFF21120C;
	private static final int BODY = 0xFF382016;
	private static final int FELT = 0xFF0D3025;
	private static final int REEL = 0xFF07120F;
	private static final int GOLD = 0xFFFFC84A;
	private static final int PALE_GOLD = 0xFFFFE7A0;
	private static final int RED = 0xFF9D2430;
	private static final int[] BULBS = { GOLD, 0xFFFFF2C2, 0xFFE95243, 0xFF55D795 };
	private static Animation animation;

	enum VerdictTier {
		BAD, GOOD, GREAT
	}

	private static final class Animation {
		private long lastElapsed;
		private long stoppedAt = -1;
		private long nextRollTick = 100;
		private int nextLapisNote;
		private boolean stopPlayed;
		private boolean landingPlayed;
		private boolean goodLandingPlayed;
		private boolean verdictPlayed;
	}

	private GamblerEntrySlot() {
	}

	static boolean typeSpinning(long elapsed) {
		return elapsed < TYPE_SPIN_MILLIS;
	}

	static boolean corpseSpinning(boolean corpsesKnown) {
		return !corpsesKnown;
	}

	static boolean visible(boolean corpsesKnown, long elapsed, long stoppedAt) {
		return !corpsesKnown || elapsed - stoppedAt < POST_ROLL_MILLIS;
	}

	static int lapisCount(List<Corpse> corpses) {
		return (int) Math.min(4, corpses.stream().filter(c -> CorpseType.LAPIS.label().equals(c.type())).count());
	}

	static long tokenPileCount(Double sessionProfit) {
		return sessionProfit == null || !Double.isFinite(sessionProfit) || sessionProfit <= 0
				? 0
				: (long) (sessionProfit / COINS_PER_TOKEN_PILE);
	}

	static VerdictTier verdictTier(String verdict) {
		if (verdict == null) return null;
		if (verdict.startsWith("§aMine:")) return VerdictTier.GREAT;
		if (verdict.startsWith("§eYour call:")) return VerdictTier.GOOD;
		if (verdict.startsWith("§cSkip:")) return VerdictTier.BAD;
		return null;
	}

	static String corpseResult(List<Corpse> corpses, int reel) {
		if (reel >= corpses.size()) return "None";
		String type = corpses.get(reel).type();
		CorpseType known = CorpseType.of(type);
		return known == null ? type : known.label();
	}

	static String serverEventText(String event) {
		return event == null ? "No server event" : event;
	}

	public static void draw(LookEntryContext context) {
		GuiGraphicsExtractor graphics = context.graphics();
		Font font = context.font();
		EntryShaft facts = context.shaft();
		ShaftNames names = context.names();
		boolean corpsesKnown = context.corpsesKnown();
		long elapsed = context.elapsedMillis();
		boolean verdictEnabled = context.verdictEnabled();
		float alpha = context.alpha();
		updateAnimation(facts, corpsesKnown, elapsed);
		if (!visible(corpsesKnown, elapsed, animation.stoppedAt)) return;

		int width = Math.min(320, Math.max(180, graphics.guiWidth() - 48));
		int height = 430;
		int left = (graphics.guiWidth() - width) / 2;
		int top = (graphics.guiHeight() - height) / 2;
		int white = ARGB.white(alpha);

		cabinet(graphics, left, top, width, height, elapsed, alpha);
		marquee(graphics, font, left, top, width, elapsed, alpha, white);

		int innerLeft = left + 15;
		int innerWidth = width - 30;
		center(graphics, font, "§6§lSHAFT TYPE", left + width / 2, top + 49, innerWidth, white);
		drawTypeReel(graphics, font, facts, names, innerLeft, top + 63, innerWidth, elapsed, alpha, white);

		center(graphics, font, "§6§lCORPSE REELS", left + width / 2, top + 112, innerWidth, white);
		drawCorpseReels(graphics, font, facts, innerLeft, top + 127, innerWidth, elapsed, corpsesKnown, alpha, white);

		drawProfitPanel(graphics, font, innerLeft, top + 243, innerWidth, 42, white, alpha);
		drawDetail(graphics, font, innerLeft, top + 294, innerWidth, 42, "§6SERVER EVENT",
				serverEventText(facts.event()), white, alpha);
		drawDetail(graphics, font, innerLeft, top + 345, innerWidth, 42, "§6STAY OR GO",
				payoutText(facts, verdictEnabled, corpsesKnown), white, alpha);
		center(graphics, font, "§8- §6GOOD LUCK §8-", left + width / 2, top + 399, innerWidth, white);
	}

	private static void drawProfitPanel(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, int height, int white,
			float alpha) {
		reelFrame(graphics, x, y, width, height, alpha);
		fill(graphics, x + 3, y + 3, width - 6, height - 6, 0xFF10251D, alpha);
		center(graphics, font, "§6TOTAL SESSION PROFIT", x + width / 2, y + 4, width - 12, white);

		Double profit = Surveyor.HUD.data().number(HudValue.COINS, Range.SESSION, false);
		String text = profit == null ? "Unavailable" : Coins.signed(profit);
		long piles = tokenPileCount(profit);
		int maxPiles = Math.max(1, Math.min(15, (width - 95) / 9));
		int shownPiles = (int) Math.min(piles, maxPiles);
		String more = piles > shownPiles ? "+" + (piles - shownPiles) : "";
		int moreWidth = more.isEmpty() ? 0 : font.width(more) + 4;
		int pileWidth = shownPiles * 9;
		int textRoom = width - 16 - pileWidth - moreWidth - (shownPiles > 0 ? 8 : 0);
		center(graphics, font, text, x + 8 + textRoom / 2, y + 21, textRoom, ARGB.multiplyAlpha(GOLD, alpha));

		int pileX = x + width - 8 - moreWidth - pileWidth;
		for (int i = 0; i < shownPiles; i++) drawTokenPile(graphics, pileX + i * 9, y + 24, alpha);
		if (!more.isEmpty()) center(graphics, font, more, x + width - 8 - moreWidth / 2, y + 22, moreWidth, white);
	}

	private static void drawTokenPile(GuiGraphicsExtractor graphics, int x, int y, float alpha) {
		for (int layer = 0; layer < 4; layer++) {
			int layerY = y + 8 - layer * 2;
			fill(graphics, x + 1, layerY, 7, 2, 0xFF9B5B1D, alpha);
			fill(graphics, x + 2, layerY, 5, 1, GOLD, alpha);
			fill(graphics, x + 3, layerY, 3, 1, PALE_GOLD, alpha);
		}
	}

	private static void updateAnimation(EntryShaft facts, boolean corpsesKnown, long elapsed) {
		if (animation == null || elapsed < animation.lastElapsed) {
			animation = new Animation();
			play(SoundEvents.NOTE_BLOCK_HAT.value(), 0.85f);
		}
		animation.lastElapsed = elapsed;

		boolean rolling = !corpsesKnown || typeSpinning(elapsed);
		while (rolling && elapsed >= animation.nextRollTick) {
			play(SoundEvents.NOTE_BLOCK_HAT.value(), 1.15f);
			animation.nextRollTick += 110;
		}

		if (!rolling && animation.stoppedAt < 0) {
			animation.stoppedAt = elapsed;
		}
		if (animation.stoppedAt < 0) return;

		long sinceStop = elapsed - animation.stoppedAt;
		if (!animation.stopPlayed) {
			play(SoundEvents.NOTE_BLOCK_BASS.value(), 0.75f);
			animation.stopPlayed = true;
		}
		if (sinceStop >= 80 && !animation.landingPlayed) {
			play(SoundEvents.NOTE_BLOCK_BIT.value(), 1.0f);
			animation.landingPlayed = true;
		}

		int lapis = lapisCount(facts.corpses());
		if (lapis > 0 && sinceStop >= 150 && !animation.goodLandingPlayed) {
			play(SoundEvents.NOTE_BLOCK_PLING.value(), 1.15f);
			animation.goodLandingPlayed = true;
		}
		for (int note = 0; note < lapis; note++) {
			long noteAt = 220 + note * 85L;
			if (sinceStop >= noteAt && animation.nextLapisNote == note) {
				play(SoundEvents.NOTE_BLOCK_CHIME.value(), 0.9f + lapis * 0.08f + note * 0.06f);
				animation.nextLapisNote++;
			}
		}

		long verdictAt = 220 + Math.max(0, lapis - 1) * 85L + 140;
		VerdictTier result = verdictTier(facts.verdict());
		if (!animation.verdictPlayed && result != null && sinceStop >= verdictAt && sinceStop < POST_ROLL_MILLIS) {
			play(verdictSound(result), result == VerdictTier.GREAT ? 1.0f : 1.1f);
			animation.verdictPlayed = true;
		}
	}

	private static SoundEvent verdictSound(VerdictTier tier) {
		return switch (tier) {
			case BAD -> SoundEvents.NOTE_BLOCK_BASS.value();
			case GOOD -> SoundEvents.EXPERIENCE_ORB_PICKUP;
			case GREAT -> SoundEvents.PLAYER_LEVELUP;
		};
	}

	private static void play(SoundEvent sound, float pitch) {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, 0.7f));
	}

	private static void cabinet(GuiGraphicsExtractor graphics, int x, int y, int width, int height, long elapsed, float alpha) {
		fill(graphics, x - 5, y - 5, width + 10, height + 10, 0xA0000000, alpha);
		fill(graphics, x - 3, y - 3, width + 6, height + 6, GOLD, alpha);
		fill(graphics, x, y, width, height, CABINET, alpha);
		fill(graphics, x + 4, y + 4, width - 8, height - 8, BODY, alpha);
		fill(graphics, x + 8, y + 8, width - 16, height - 16, CABINET, alpha);
		fill(graphics, x + 9, y + 9, width - 18, height - 18, FELT, alpha);
		fill(graphics, x + 9, y + 9, width - 18, 2, PALE_GOLD, alpha);
		fill(graphics, x + 9, y + height - 11, width - 18, 2, GOLD, alpha);

		for (int i = 0; i < 7; i++) {
			int bulbY = y + 55 + i * 22;
			int color = BULBS[Math.floorMod(i + (int) (elapsed / 180), BULBS.length)];
			bulb(graphics, x + 5, bulbY, color, alpha);
			bulb(graphics, x + width - 9, bulbY, BULBS[Math.floorMod(i + 2 + (int) (elapsed / 180), BULBS.length)], alpha);
		}

		int leverX = x + width + 5;
		fill(graphics, leverX + 4, y + 86, 5, 58, 0xFF4A3324, alpha);
		fill(graphics, leverX + 6, y + 88, 2, 54, PALE_GOLD, alpha);
		fill(graphics, leverX, y + 79, 14, 14, GOLD, alpha);
		fill(graphics, leverX + 2, y + 81, 10, 10, RED, alpha);
		fill(graphics, leverX + 4, y + 83, 6, 6, 0xFFE94F52, alpha);
		fill(graphics, leverX + 2, y + 140, 10, 4, GOLD, alpha);
	}

	private static void marquee(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, long elapsed, float alpha, int white) {
		fill(graphics, x + 15, y + 13, width - 30, 30, 0xFF50171B, alpha);
		fill(graphics, x + 18, y + 16, width - 36, 24, 0xFF781D22, alpha);
		fill(graphics, x + 20, y + 17, width - 40, 1, PALE_GOLD, alpha);
		fill(graphics, x + 20, y + 38, width - 40, 1, GOLD, alpha);
		center(graphics, font, "§6§lSHAFT JACKPOT", x + width / 2, y + 23, width - 62, white);

		int lights = Math.max(8, (width - 34) / 14);
		for (int i = 0; i < lights; i++) {
			int bulbX = x + 20 + i * (width - 40) / Math.max(1, lights - 1);
			int color = BULBS[Math.floorMod(i - (int) (elapsed / 100), BULBS.length)];
			bulb(graphics, bulbX, y + 9, color, alpha);
			bulb(graphics, bulbX, y + 44, color, alpha);
		}
	}

	private static void drawTypeReel(GuiGraphicsExtractor graphics, Font font, EntryShaft facts, ShaftNames names, int x, int y,
			int width, long elapsed, float alpha, int white) {
		reelFrame(graphics, x, y, width, 38, alpha);
		fill(graphics, x + 4, y + 4, width - 8, 30, REEL, alpha);
		int middleWidth = width * 3 / 5;
		int middleX = x + (width - middleWidth) / 2;
		fill(graphics, middleX, y + 5, middleWidth, 28, 0xFF173D2D, alpha);
		fill(graphics, middleX, y + 5, middleWidth, 1, GOLD, alpha);
		fill(graphics, middleX, y + 32, middleWidth, 1, GOLD, alpha);
		fill(graphics, middleX - 1, y + 7, 1, 24, GOLD, alpha);
		fill(graphics, middleX + middleWidth, y + 7, 1, 24, GOLD, alpha);

		List<String> codes = names.codes();
		int index = codes.isEmpty() ? 0 : (int) (Math.max(0, elapsed) / 65 % codes.size());
		String previous = adjacentType(names, codes, index - 1);
		String next = adjacentType(names, codes, index + 1);
		int sideColor = ARGB.multiplyAlpha(0xFF8A9B90, alpha);
		center(graphics, font, "«  " + previous, x + width / 6, y + 14, width / 3 - 4, sideColor);
		center(graphics, font, "  " + next + "  »", x + width * 5 / 6, y + 14, width / 3 - 4, sideColor);

		String result;
		if (typeSpinning(elapsed)) {
			result = codes.isEmpty() ? "Rolling..." : names.coloredName(codes.get(index), "1");
		} else if (facts.type() == null) {
			result = "Searching...";
		} else {
			result = names.coloredName(facts.type(), facts.variant());
		}
		center(graphics, font, result, x + width / 2, y + 14, middleWidth - 8, white);
	}

	private static String adjacentType(ShaftNames names, List<String> codes, int index) {
		if (codes.isEmpty()) return "???";
		return names.shaftName(codes.get(Math.floorMod(index, codes.size())), "1");
	}

	private static void drawCorpseReels(GuiGraphicsExtractor graphics, Font font, EntryShaft facts, int x, int y, int width,
			long elapsed, boolean corpsesKnown, float alpha, int white) {
		int gap = 8;
		int reelWidth = Math.min(72, (width - gap * 3) / 4);
		int reelsWidth = reelWidth * 4 + gap * 3;
		int firstX = x + (width - reelsWidth) / 2;
		for (int reel = 0; reel < 4; reel++) {
			int reelX = firstX + reel * (reelWidth + gap);
			reelFrame(graphics, reelX, y, reelWidth, 96, alpha);
			center(graphics, font, "§7" + String.format(Locale.ROOT, "%02d", reel + 1), reelX + reelWidth / 2, y + 4,
					reelWidth - 8, white);
			fill(graphics, reelX + 4, y + 17, reelWidth - 8, 74, REEL, alpha);
			fill(graphics, reelX + 5, y + 39, reelWidth - 10, 25, 0xFF17402F, alpha);
			fill(graphics, reelX + 5, y + 39, reelWidth - 10, 1, GOLD, alpha);
			fill(graphics, reelX + 5, y + 63, reelWidth - 10, 1, GOLD, alpha);

			boolean rolling = corpseSpinning(corpsesKnown);
			String result = rolling ? spinningCorpse(elapsed, reel) : corpseResult(facts.corpses(), reel);
			String above = rolling ? spinningCorpse(elapsed - 65, reel) : adjacentCorpse(result, -1);
			String below = rolling ? spinningCorpse(elapsed + 65, reel) : adjacentCorpse(result, 1);
			center(graphics, font, above.toUpperCase(Locale.ROOT), reelX + reelWidth / 2, y + 23, reelWidth - 10,
					ARGB.multiplyAlpha(0xFF77877E, alpha));
			int resultColor = result.equals("None") ? PALE_GOLD : CorpseType.argb(result);
			center(graphics, font, result.toUpperCase(Locale.ROOT), reelX + reelWidth / 2, y + 46, reelWidth - 10,
					ARGB.multiplyAlpha(resultColor, alpha));
			center(graphics, font, below.toUpperCase(Locale.ROOT), reelX + reelWidth / 2, y + 69, reelWidth - 10,
					ARGB.multiplyAlpha(0xFF77877E, alpha));
		}
	}

	private static String adjacentCorpse(String result, int offset) {
		int index = CORPSE_SYMBOLS.indexOf(result);
		if (index < 0) index = CORPSE_SYMBOLS.size() - 1;
		return CORPSE_SYMBOLS.get(Math.floorMod(index + offset, CORPSE_SYMBOLS.size()));
	}

	private static String spinningCorpse(long elapsed, int reel) {
		long tick = Math.max(0, elapsed) / 65;
		return CORPSE_SYMBOLS.get((int) ((tick + reel) % CORPSE_SYMBOLS.size()));
	}

	private static void drawDetail(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, int height, String label,
			String value, int white, float alpha) {
		reelFrame(graphics, x, y, width, height, alpha);
		fill(graphics, x + 3, y + 3, width - 6, height - 6, 0xFF10251D, alpha);
		center(graphics, font, label, x + width / 2, y + 4, width - 12, white);
		center(graphics, font, value, x + width / 2, y + 20, width - 12, ARGB.multiplyAlpha(GOLD, alpha));
	}

	private static String payoutText(EntryShaft facts, boolean verdictEnabled, boolean corpsesKnown) {
		if (!verdictEnabled) return "Disabled";
		if (facts.verdict() != null) return facts.verdict();
		if (!corpsesKnown) return "Waiting for corpses";
		return facts.corpses().isEmpty() ? "No corpses" : "No estimate";
	}

	private static void reelFrame(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float alpha) {
		fill(graphics, x, y, width, height, GOLD, alpha);
		fill(graphics, x + 2, y + 2, width - 4, height - 4, 0xFF49301B, alpha);
		fill(graphics, x + 4, y + 4, width - 8, height - 8, 0xFFB7883F, alpha);
	}

	private static void bulb(GuiGraphicsExtractor graphics, int centerX, int centerY, int color, float alpha) {
		fill(graphics, centerX - 3, centerY - 3, 6, 6, 0xFF2A130D, alpha);
		fill(graphics, centerX - 2, centerY - 2, 4, 4, color, alpha);
		fill(graphics, centerX - 1, centerY - 1, 2, 2, PALE_GOLD, alpha);
	}

	private static void fill(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color, float alpha) {
		if (width <= 0 || height <= 0) return;
		graphics.fill(x, y, x + width, y + height, ARGB.multiplyAlpha(color, alpha));
	}

	private static void center(GuiGraphicsExtractor graphics, Font font, String text, int centerX, int y, int room, int color) {
		if (room <= 0) return;
		int textWidth = font.width(text);
		float scale = textWidth <= room ? 1 : (float) room / textWidth;
		graphics.pose().pushMatrix();
		try {
			graphics.pose().translate(centerX, y);
			graphics.pose().scale(scale, scale);
			graphics.text(font, text, -textWidth / 2, 0, color, true);
		} finally {
			graphics.pose().popMatrix();
		}
	}
}
