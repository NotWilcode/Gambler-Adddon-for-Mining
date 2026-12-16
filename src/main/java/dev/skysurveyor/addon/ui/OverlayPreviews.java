package dev.skysurveyor.addon.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

import dev.skysurveyor.addon.SurveyorBridge;
import dev.skysurveyor.addon.mining.MiningLevels;
import dev.skysurveyor.addon.mining.MiningXp;
import dev.skysurveyor.addon.mining.MiningXpBar;
import dev.skysurveyor.addon.ui.PristinePopupSettings.GuiPosition;

/** Draws a lifelike stand-in for each movable overlay so the position editor can show all of them at once. */
final class OverlayPreviews {
	private OverlayPreviews() {
	}

	static void draw(GuiPosition position, GuiGraphicsExtractor g, Font font, GuiLayout.Rect r, long now) {
		switch (position) {
			case MINING_XP -> MiningXpBar.drawAt(g, font, r.x(), r.y(), miningProgress(), now, true);
			case SHAFT_ENTRY -> shaftEntry(g, font, r, now);
			case COMBO -> combo(g, font, r, now);
			case TOASTS -> toasts(g, font, r);
			case BANNER -> banner(g, font, r, now);
		}
	}

	private static MiningLevels.Progress miningProgress() {
		// use the player's real progress; fall back to a sample before any XP has been seen
		return MiningXp.totalXp() > 0 ? MiningXp.progress() : MiningLevels.progress(MiningLevels.totalExp(7) + 400);
	}

	private static void shaftEntry(GuiGraphicsExtractor g, Font font, GuiLayout.Rect r, long now) {
		boolean dopamine = SurveyorBridge.installed() ? WheelStyle.dopamine() : WheelStyle.standaloneDopamine();
		if (dopamine) {
			DopamineStyle.panel(g, r.x(), r.y(), r.w(), r.h(), now);
			DopamineStyle.text(g, font, "SHAFT ENTRY", r.x() + r.w() / 2f, r.y() + 10, 1.4f, DopamineStyle.GOLD, true,
					true, now);
			int count = SurveyorBridge.installed() ? 4 : 4;
			int cell = Math.min(60, (r.w() - 24 - 5 * (count - 1)) / count);
			int first = r.x() + (r.w() - (cell * count + 5 * (count - 1))) / 2;
			int cellTop = r.y() + Math.min(76, r.h() / 3);
			for (int i = 0; i < count; i++) {
				int cx = first + i * (cell + 5);
				DopamineStyle.fill(g, cx - 2, cellTop - 2, cell + 4, 65, DopamineStyle.INK);
				DopamineStyle.fill(g, cx, cellTop, cell, 61, DopamineStyle.BODY_LIGHT);
				DopamineStyle.fill(g, cx, cellTop, cell, 2, DopamineStyle.rainbow(now, i * 0.12f));
			}
			return;
		}
		if (SurveyorBridge.installed()) {
			CasinoStyle.cabinet(g, r.x(), r.y(), r.w(), r.h(), 1f);
			CasinoStyle.bulbRow(g, r.x() + 14, r.y() + 4, r.w() - 28, now, 180, 1f);
			CasinoStyle.fill(g, r.x() + 14, r.y() + 10, r.w() - 28, 22, 0xFF781D22, 1f);
			g.centeredText(font, "SHAFT ENTRY", r.x() + r.w() / 2, r.y() + 17, CasinoStyle.PALE_GOLD);
			int reelW = (r.w() - 40) / 3;
			for (int i = 0; i < 3; i++) {
				CasinoStyle.reelFrame(g, r.x() + 15 + i * (reelW + 5), r.y() + 60, reelW, 60, 1f);
			}
			g.centeredText(font, "(full size preview)", r.x() + r.w() / 2, r.y() + r.h() - 28, CasinoStyle.PALE_GOLD);
			return;
		}
		DopamineStyle.fill(g, r.x() - 3, r.y() - 3, r.w() + 6, r.h() + 6, 0xA0000000);
		DopamineStyle.fill(g, r.x(), r.y(), r.w(), r.h(), 0xFF14251F);
		DopamineStyle.outline(g, r.x(), r.y(), r.w(), r.h(), CasinoStyle.GOLD);
		g.centeredText(font, "SHAFT ENTRY", r.x() + r.w() / 2, r.y() + 8, CasinoStyle.PALE_GOLD);
		int cell = 48;
		int gap = 5;
		int first = r.x() + (r.w() - (cell * 4 + gap * 3)) / 2;
		for (int i = 0; i < 4; i++) {
			int cx = first + i * (cell + gap);
			DopamineStyle.fill(g, cx, r.y() + 76, cell, 61, CasinoStyle.REEL);
			DopamineStyle.outline(g, cx, r.y() + 76, cell, 61, CasinoStyle.GOLD);
		}
		DopamineStyle.fill(g, r.x() + 12, r.y() + 29, r.w() - 24, 32, CasinoStyle.REEL);
		DopamineStyle.outline(g, r.x() + 12, r.y() + 29, r.w() - 24, 32, CasinoStyle.GOLD);
	}

	private static void combo(GuiGraphicsExtractor g, Font font, GuiLayout.Rect r, long now) {
		int combo = GuiLayout.SAMPLE_COMBO;
		String text = "x" + combo + " COMBO!";
		float scale = GuiLayout.comboScale();
		float textWidth = font.width(text) * scale;
		PristineText.draw(g, font, text, r.x() + textWidth / 2f, r.y(), scale,
				ARGB.color(255, PristineCombo.color(combo)), 255, new PristineText.Style(true, false, 0f), now);
		int barY = (int) (r.y() + font.lineHeight * scale + 4);
		int barWidth = Math.max(60, (int) textWidth);
		g.fill(r.x(), barY, r.x() + barWidth, barY + 3, ARGB.color(160, 0xFF000000));
		float remaining = 1f - (now % 6_000L) / 6_000f;
		g.fill(r.x(), barY, r.x() + (int) (barWidth * remaining), barY + 3, ARGB.color(255, PristineCombo.color(combo)));
	}

	private static void toasts(GuiGraphicsExtractor g, Font font, GuiLayout.Rect r) {
		int boxHeight = font.lineHeight + 8;
		for (int i = 0; i < GuiLayout.TOAST_GEMS.length; i++) {
			String text = GuiLayout.toastText(i);
			int boxWidth = font.width(text) + 14;
			int x = r.x() + r.w() - boxWidth;
			int y = r.y() + i * (boxHeight + 3);
			int gemColor = PristineRewardPopups.gemstoneColor(GuiLayout.TOAST_GEMS[i]);
			g.fill(x, y, x + boxWidth, y + boxHeight, ARGB.color(178, 0xFF10211B));
			g.fill(x, y, x + 2, y + boxHeight, ARGB.color(255, gemColor));
			g.outline(x, y, boxWidth, boxHeight, ARGB.color(127, DopamineStyle.GOLD));
			g.text(font, text, x + 7, y + 4, ARGB.color(255, gemColor), true);
		}
	}

	private static void banner(GuiGraphicsExtractor g, Font font, GuiLayout.Rect r, long now) {
		float cx = r.x() + r.w() / 2f;
		int titleHeight = (int) Math.ceil(font.lineHeight * 3.0f);
		g.fill(r.x() - 10, r.y() - 6, r.x() + r.w() + 10, r.y() + r.h() + 6, ARGB.color(102, 0xFF000000));
		PristineText.draw(g, font, "NEW RECORD!", cx, r.y(), 3.0f, ARGB.color(255, DopamineStyle.GOLD), 255,
				new PristineText.Style(true, false, 0f), now);
		PristineText.draw(g, font, "Best combo: x12", cx, r.y() + titleHeight + 6, 1.5f, ARGB.color(255, 0xFFF4E6BE), 255,
				PristineText.Style.PLAIN, now);
	}
}
