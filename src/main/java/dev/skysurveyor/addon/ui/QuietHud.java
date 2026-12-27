package dev.skysurveyor.addon.ui;

import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import dev.skysurveyor.addon.mining.MiningLevels;
import dev.skysurveyor.addon.mining.MiningXp;
import dev.skysurveyor.addon.mining.SessionGoals;
import dev.skysurveyor.addon.ui.PristinePopupSettings.Effect;

/** The small, still corner readout: the whole HUD in Zen mode, and just the goal line otherwise. */
final class QuietHud {
	private static final int TEXT = 0xFFB8C4BC;
	private static final long DONE_MILLIS = 4_000;
	private static final SessionGoals GOALS = new SessionGoals();
	private static final long STARTED = PristineEffects.nowMillis();

	private static long procs;
	private static long gems;
	private static long doneAt = -DONE_MILLIS;

	private QuietHud() {
	}

	static void record(int amount) {
		procs++;
		gems += amount;
		if (!PristinePopupSettings.isOn(Effect.GOALS) || !GOALS.record(amount)) return;
		doneAt = PristineEffects.nowMillis();
		// outside Zen mode a finished goal gets a banner; in Zen the line just says so
		if (!PristinePopupSettings.zen()) {
			PristineEffects.enqueue(new PristineEffects.BannerSpec("goal:" + GOALS.completed(), "GOAL COMPLETE!",
					"Goals this session: " + GOALS.completed(), 0xFFFFC84A, false, 3_000));
		}
	}

	static void draw(GuiGraphicsExtractor graphics, Font font, long now) {
		if (Minecraft.getInstance().gui.hud.isHidden()) return;
		int y = 4;
		if (PristinePopupSettings.zen()) {
			long minutes = (now - STARTED) / 60_000;
			MiningLevels.Progress level = MiningXp.progress();
			y = line(graphics, font, String.format(Locale.ROOT, "%dh %02dm  |  %,d pristines  |  %,d gems",
					minutes / 60, minutes % 60, procs, gems), y);
			y = line(graphics, font, level.maxed() ? "Mining " + level.level() + " (max)"
					: String.format(Locale.ROOT, "Mining %d  %d%%", level.level(), (int) (level.fraction() * 100)), y);
		}
		if (PristinePopupSettings.isOn(Effect.GOALS)) {
			line(graphics, font, now - doneAt < DONE_MILLIS ? "Goal complete" : GOALS.label(), y);
		}
	}

	private static int line(GuiGraphicsExtractor graphics, Font font, String text, int y) {
		graphics.text(font, text, 4, y, TEXT, true);
		return y + font.lineHeight + 2;
	}
}
