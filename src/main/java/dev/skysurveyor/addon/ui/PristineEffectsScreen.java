package dev.skysurveyor.addon.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

import dev.skysurveyor.addon.ui.PristinePopupSettings.Effect;

public final class PristineEffectsScreen extends JuicyScreen {
	private static final int PANEL_WIDTH = 340;
	private static final int ROW_H = 20;

	public PristineEffectsScreen(Screen parent) {
		super(parent, "Pristine Effects");
	}

	private void toggleEffect(Effect effect) {
		PristinePopupSettings.toggle(effect);
		saved(PristinePopupSettings.save());
	}

	@Override
	protected void drawContent(GuiGraphicsExtractor g, long now) {
		Effect[] effects = Effect.values();
		int effectRows = (effects.length + 1) / 2;
		int recordsH = 50;
		int panelW = Math.min(PANEL_WIDTH, width - 16);
		int panelH = 44 + effectRows * (ROW_H + 2) + 6 + 22 + 6 + recordsH + 6 + 22 + 16;
		int left = (width - panelW) / 2;
		int top = (height - panelH) / 2;
		float centerX = width / 2f;

		beginPop(g, centerX, height / 2f, panelH);
		try {
			DopamineStyle.panel(g, left, top, panelW, panelH, now);
			DopamineStyle.sparkles(g, left, top, panelW, panelH, now, 12, 7);
			int bob = (int) Math.round(Math.sin(now / 260.0) * 1.5);
			DopamineStyle.text(g, font, "PRISTINE EFFECTS", centerX, top + 10 + bob, 2f, DopamineStyle.GOLD, true, true,
					now);
			g.centeredText(font, PristinePopupSettings.zen() ? "Zen mode is on: most of these are paused." : "Flip anything on or off.", width / 2, top + 31, DopamineStyle.PALE_GOLD);

			int gap = 6;
			int cellW = (panelW - 20 - gap) / 2;
			int y = top + 44;
			for (int i = 0; i < effects.length; i++) {
				Effect effect = effects[i];
				int x = left + 10 + (i % 2) * (cellW + gap);
				int rowY = y + (i / 2) * (ROW_H + 2);
				toggleRow(g, "effect:" + effect.key(), effect.label(), x, rowY, cellW, ROW_H,
						PristinePopupSettings.isEnabled(effect), () -> toggleEffect(effect));
			}
			y += effectRows * (ROW_H + 2) + 6;

			int x = left + 10;
			int w = panelW - 20;
			int third = (w - 2 * gap) / 3;
			button(g, "TEST GREAT", x, y, third, 22, DopamineStyle.BLUE,
					() -> PristineRewardPopups.preview("Jade", 100));
			button(g, "TEST JACKPOT", x + third + gap, y, third, 22, DopamineStyle.ORANGE,
					() -> PristineRewardPopups.preview("Ruby", 150));
			button(g, "TEST 500", x + 2 * (third + gap), y, third, 22, DopamineStyle.PINK,
					PristineEffects::previewGrandMilestone);
			y += 28;

			drawRecords(g, x, y, w, recordsH, now);
			y += recordsH + 6;
			button(g, "DONE", x, y, w, 22, DopamineStyle.GREEN, this::onClose);
			y += 28;
			drawStatus(g, centerX, y);
		} finally {
			endPop(g);
		}
	}

	private void drawRecords(GuiGraphicsExtractor g, int x, int y, int w, int h, long now) {
		PristineRecords records = PristineEffects.records();
		DopamineStyle.rowPlate(g, x, y, w, h, false);
		String bestProc = records.bestProc() > 0
				? records.bestProcGem() + " x" + PristineEffects.format(records.bestProc())
				: "none yet";

		g.centeredText(font, "BEST PROC", x + w / 2, y + 4, DopamineStyle.TEXT_DIM);
		DopamineStyle.text(g, font, bestProc, x + w / 2f, y + 14, 1f, DopamineStyle.PALE_GOLD, records.bestProc() > 0,
				records.bestProc() > 0, now);

		int third = w / 3;
		String[] labels = { "BEST COMBO", "COINS / HOUR", "PRISTINES" };
		String[] values = { "x" + records.bestCombo(), PristineMilestones.compact(records.bestCoinsPerHour()),
				PristineEffects.format(records.totalPristines()) };
		for (int i = 0; i < 3; i++) {
			int cx = x + third * i + third / 2;
			g.centeredText(font, labels[i], cx, y + 28, DopamineStyle.TEXT_DIM);
			DopamineStyle.text(g, font, values[i], cx, y + 39, 1f, DopamineStyle.GOLD, false, false, now);
		}
	}
}
