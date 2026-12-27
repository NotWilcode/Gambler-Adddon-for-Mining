package dev.skysurveyor.addon.mining;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import dev.skysurveyor.addon.ui.DopamineStyle;
import dev.skysurveyor.addon.ui.GuiLayout;
import dev.skysurveyor.addon.ui.PristinePopupSettings;
import dev.skysurveyor.addon.ui.PristinePopupSettings.GuiPosition;

public final class MiningXpBar {
	private static final long BANNER_MILLIS = 3_000;
	private static final long GAIN_MILLIS = 1_000;
	private static final long BUMP_MILLIS = 240;
	private static final int MAX_GAINS = 6;
	private static final List<Gain> GAINS = new ArrayList<>();

	private static long lastSessionXp = -1;
	private static long bumpAt = -10_000;
	private static boolean pendingBurst;
	private static int celebratedLevel = -1;

	private record Gain(long amount, long at) {
	}

	private MiningXpBar() {
	}

	static String label(MiningLevels.Progress p) {
		if (p.maxed()) return "Mining " + p.level() + "  MAX";
		return String.format(Locale.ROOT, "Mining %d  %,d / %,d", p.level(), p.intoLevel(), p.needed());
	}

	/** 1.0 right after a level-up, fading to 0 over the banner time. */
	static float flash(long sinceLevelUp) {
		if (sinceLevelUp < 0 || sinceLevelUp >= BANNER_MILLIS) return 0f;
		return 1f - sinceLevelUp / (float) BANNER_MILLIS;
	}

	// ---- per-frame entry point ---------------------------------------------------------------------------------

	public static void draw(GuiGraphicsExtractor graphics, Font font) {
		long now = DopamineStyle.now();
		int sw = graphics.guiWidth();
		int sh = graphics.guiHeight();
		trackGains(now);

		MiningLevels.Progress p = MiningXp.progress();
		if (!PristinePopupSettings.isGuiVisible(GuiPosition.MINING_XP)) {
			GAINS.clear();
			pendingBurst = false;
			return;
		}
		GuiLayout.Rect r = GuiLayout.unscaled(GuiPosition.MINING_XP, font, sw, sh);
		GuiLayout.push(graphics, GuiPosition.MINING_XP, font, sw, sh);
		drawAt(graphics, font, r.x(), r.y(), p, now, false);

		if (pendingBurst) {
			pendingBurst = false;
			float headX = r.x() + 42 + (r.w() - 50) * (float) p.fraction();
			DopamineStyle.burst(GuiLayout.screenX(GuiPosition.MINING_XP, font, sw, sh, headX),
					GuiLayout.screenY(GuiPosition.MINING_XP, font, sw, sh, r.y() + 24), 10, DopamineStyle.GOLD, false);
		}
		drawGains(graphics, font, r, now);
		drawLevelUp(graphics, font, r, GuiLayout.current(GuiPosition.MINING_XP, font, sw, sh), now);
		GuiLayout.pop(graphics);
	}

	private static void trackGains(long now) {
		long session = MiningXp.sessionXp();
		if (lastSessionXp < 0 || session < lastSessionXp) {
			lastSessionXp = session;
			return;
		}
		if (session > lastSessionXp) {
			GAINS.add(new Gain(session - lastSessionXp, now));
			while (GAINS.size() > MAX_GAINS) GAINS.remove(0);
			lastSessionXp = session;
			bumpAt = now;
			pendingBurst = true;
		}
	}

	// ---- the bar ------------------------------------------------------------------------------------------------

	/** Draws the bar with its top-left at (x, y). {@code preview} is the editor's static sample. */
	public static void drawAt(GuiGraphicsExtractor g, Font font, int x, int y, MiningLevels.Progress p, long now,
			boolean preview) {
		int w = GuiLayout.MINING_XP_W;
		int h = GuiLayout.MINING_XP_H;
		float bump = preview ? 0f : Math.max(0f, 1f - (now - bumpAt) / (float) BUMP_MILLIS);
		float scale = 1f + 0.07f * bump;
		float cx = x + w / 2f;
		float cy = y + h / 2f;
		int bob = (int) Math.round(Math.sin(now / 320.0));
		boolean leveling = !preview && flash(MiningXp.millisSinceLevelUp()) > 0f;

		g.pose().pushMatrix();
		try {
			g.pose().translate(cx, cy + bob);
			g.pose().scale(scale, scale);
			g.pose().translate(-cx, -cy);

			DopamineStyle.panel(g, x, y, w, h, now);
			if (leveling) DopamineStyle.outline(g, x - 3, y - 3, w + 6, h + 6, DopamineStyle.rainbow(now, 0f));

			// level badge
			int bs = 28;
			int bx = x + 6;
			int by = y + 9;
			DopamineStyle.fill(g, bx - 2, by - 2, bs + 4, bs + 4, DopamineStyle.INK);
			DopamineStyle.fill(g, bx, by, bs, bs, DopamineStyle.rainbow(now, 0f));
			DopamineStyle.fill(g, bx + 3, by + 3, bs - 6, bs - 6, p.maxed() ? DopamineStyle.GOLD : 0xFF173D2E);
			DopamineStyle.fill(g, bx + 3, by + 3, bs - 6, 1, 0x70FFFFFF);
			String level = Integer.toString(p.level());
			float levelScale = level.length() >= 3 ? 1.0f : 1.5f;
			DopamineStyle.text(g, font, level, bx + bs / 2f, by + (bs - font.lineHeight * levelScale) / 2f + 0.5f,
					levelScale, 0xFFFFFFFF, true, false, now);

			int tx = x + 42;
			int tw = w - 50;
			DopamineStyle.shadowText(g, font, "MINING", tx, y + 7, DopamineStyle.PALE_GOLD);
			if (p.maxed()) {
				DopamineStyle.text(g, font, "MAX LEVEL!", tx + tw - font.width("MAX LEVEL!") / 2f, y + 7, 1f,
						DopamineStyle.GOLD, true, true, now);
			} else {
				String percent = (int) Math.floor(p.fraction() * 100) + "%";
				DopamineStyle.shadowText(g, font, percent, tx + tw - font.width(percent), y + 7, DopamineStyle.GOLD);
			}

			DopamineStyle.rainbowBar(g, tx, y + 19, tw, 10, (float) p.fraction(), now);

			String xp = p.maxed() ? "MAX" : String.format(Locale.ROOT, "%,d / %,d XP", p.intoLevel(), p.needed());
			g.text(font, xp, tx + (tw - font.width(xp)) / 2, y + 32, 0xFFCFE9DC, true);

			DopamineStyle.sparkles(g, x, y, w, h, now, 5, 11);
		} finally {
			g.pose().popMatrix();
		}
	}

	private static void drawGains(GuiGraphicsExtractor g, Font font, GuiLayout.Rect r, long now) {
		GAINS.removeIf(gain -> now - gain.at() >= GAIN_MILLIS);
		for (Gain gain : GAINS) {
			float t = (now - gain.at()) / (float) GAIN_MILLIS;
			float rise = t * 24f;
			int alpha = (int) (255 * (1f - t * t));
			float scale = 1f + 0.5f * Math.max(0f, 1f - t * 4f);
			float jitter = ((gain.at() / 7) % 41) - 20;
			DopamineStyle.textFaded(g, font, "+" + String.format(Locale.ROOT, "%,d", gain.amount()) + " XP",
					r.x() + r.w() / 2f + jitter, r.y() + 2 - rise * 0.9f, scale, DopamineStyle.GOLD, alpha, true, false, now);
		}
	}

	private static void drawLevelUp(GuiGraphicsExtractor g, Font font, GuiLayout.Rect r, GuiLayout.Rect screen,
			long now) {
		long since = MiningXp.millisSinceLevelUp();
		if (flash(since) <= 0f) return;

		int level = MiningXp.levelUpLevel();
		if (level != celebratedLevel) {
			celebratedLevel = level;
			DopamineStyle.bigCelebration(screen.x(), screen.y(), screen.x() + screen.w(), screen.y() + screen.h());
		}

		long left = BANNER_MILLIS - since;
		int alpha = left < 500 ? (int) (255 * left / 500) : 255;
		float pop = Math.max(0.01f, DopamineStyle.pop(since));
		float scale = 2.5f * pop;
		String banner = "MINING LEVEL " + level + "!";
		DopamineStyle.textFaded(g, font, banner, r.x() + r.w() / 2f, r.y() + r.h() + 10 + font.lineHeight * 2.5f * (1f - pop) / 2f,
				scale, DopamineStyle.GOLD, alpha, true, true, now);
	}
}
