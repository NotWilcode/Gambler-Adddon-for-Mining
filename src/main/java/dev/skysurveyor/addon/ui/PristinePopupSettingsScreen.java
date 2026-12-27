package dev.skysurveyor.addon.ui;

import java.util.Locale;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

import dev.skysurveyor.addon.SurveyorBridge;

public final class PristinePopupSettingsScreen extends JuicyScreen {
	private static final int PANEL_WIDTH = 340;
	private static final int ROWS = 10;

	public PristinePopupSettingsScreen(Screen parent) {
		super(parent, "Pristine Popup Settings");
	}

	/** Runs a settings change and saves it, like every click in the old screen did. */
	private void change(Runnable change) {
		change.run();
		saved(PristinePopupSettings.save());
	}

	@Override
	protected void drawContent(GuiGraphicsExtractor g, long now) {
		int panelW = Math.min(PANEL_WIDTH, width - 16);
		int rowH = 22;
		int rows = ROWS + (SurveyorBridge.installed() ? 1 : 0);
		int panelH = 120 + rows * (rowH + 2);
		int left = (width - panelW) / 2;
		int top = (height - panelH) / 2;
		float centerX = width / 2f;

		beginPop(g, centerX, height / 2f, panelH);
		try {
			DopamineStyle.panel(g, left, top, panelW, panelH, now);
			DopamineStyle.sparkles(g, left, top, panelW, panelH, now, 12, 3);

			int bob = (int) Math.round(Math.sin(now / 260.0) * 1.5);
			DopamineStyle.text(g, font, "PRISTINE POPUPS", centerX, top + 10 + bob, 2f, DopamineStyle.GOLD, true, true,
					now);
			g.centeredText(font, "Tweak it! Every click saves.", width / 2, top + 31, DopamineStyle.PALE_GOLD);

			int x = left + 10;
			int w = panelW - 20;
			int y = top + 44;
			int step = rowH + 2;

			toggleRow(g, "zen", "Zen mode (quiet)", x, y, w, rowH, PristinePopupSettings.zen(),
					() -> change(PristinePopupSettings::toggleZen));
			y += step;
			stepperRow(g, "Number size", String.format(Locale.ROOT, "%.1fx", PristinePopupSettings.numberScale()), x, y,
					w, rowH, () -> change(() -> PristinePopupSettings.adjustNumberScale(-0.5f)),
					() -> change(() -> PristinePopupSettings.adjustNumberScale(0.5f)));
			y += step;
			stepperRow(g, "Name size", String.format(Locale.ROOT, "%.2fx", PristinePopupSettings.nameScale()), x, y, w,
					rowH, () -> change(() -> PristinePopupSettings.adjustNameScale(-0.25f)),
					() -> change(() -> PristinePopupSettings.adjustNameScale(0.25f)));
			y += step;
			stepperRow(g, "Duration",
					String.format(Locale.ROOT, "%.2fs", PristinePopupSettings.durationMillis() / 1000.0), x, y, w, rowH,
					() -> change(() -> PristinePopupSettings.adjustDuration(-250)),
					() -> change(() -> PristinePopupSettings.adjustDuration(250)));
			y += step;
			toggleRow(g, "name", "Show name", x, y, w, rowH, PristinePopupSettings.showGemstoneName(),
					() -> change(PristinePopupSettings::toggleGemstoneName));
			y += step;

			// color picker row
			DopamineStyle.rowPlate(g, x, y, w, rowH, false);
			DopamineStyle.shadowText(g, font, "Color: " + PristinePopupSettings.colorName(), x + 6,
					y + (rowH - font.lineHeight) / 2 + 1, 0xFFFFFFFF);
			int nextW = 58;
			int swatch = rowH - 6;
			int nextX = x + w - nextW - 4;
			int swatchX = nextX - swatch - 8;
			DopamineStyle.fill(g, swatchX - 1, y + 2, swatch + 2, swatch + 2, DopamineStyle.INK);
			DopamineStyle.fill(g, swatchX, y + 3, swatch, swatch, PristinePopupSettings.selectedColor());
			DopamineStyle.shine(g, swatchX, y + 3, swatch, swatch, now, 0x50);
			button(g, "NEXT", nextX, y + 2, nextW, rowH - 4, DopamineStyle.PURPLE,
					() -> change(PristinePopupSettings::cycleColor));
			y += step;

			toggleRow(g, "match", "Match gemstone color", x, y, w, rowH, PristinePopupSettings.matchGemstoneColor(),
					() -> change(PristinePopupSettings::toggleMatchGemstoneColor));
			y += step;
			toggleRow(g, "icon", "Show gemstone icon", x, y, w, rowH, PristinePopupSettings.showGemstoneIcon(),
					() -> change(PristinePopupSettings::toggleGemstoneIcon));
			y += step;
			toggleRow(g, "bg", "Show background", x, y, w, rowH, PristinePopupSettings.showBackground(),
					() -> change(PristinePopupSettings::toggleBackground));
			y += step;

			DopamineStyle.rowPlate(g, x, y, w, rowH, false);
			DopamineStyle.shadowText(g, font, "Shaft wheel look", x + 6, y + (rowH - font.lineHeight) / 2 + 1,
					0xFFFFFFFF);
			button(g, PristinePopupSettings.wheelChoice().label(), x + w - 98, y + 2, 94, rowH - 4,
					DopamineStyle.PINK, () -> change(PristinePopupSettings::cycleWheelChoice));
			y += step;

			// Surveyor's own HUD boxes and sidebar painted in a Gambler look. Only when Surveyor is installed.
			if (SurveyorBridge.installed()) {
				DopamineStyle.rowPlate(g, x, y, w, rowH, false);
				DopamineStyle.shadowText(g, font, "Surveyor GUI look", x + 6, y + (rowH - font.lineHeight) / 2 + 1,
						0xFFFFFFFF);
				button(g, PristinePopupSettings.lookChoice().label(), x + w - 98, y + 2, 94, rowH - 4,
						DopamineStyle.GREEN, () -> change(PristinePopupSettings::cycleLookChoice));
				y += step;
			}
			y += 4;

			int half = (w - 6) / 2;
			button(g, "MORE EFFECTS", x, y, half, 22, DopamineStyle.BLUE,
					() -> minecraft.gui.setScreen(new PristineEffectsScreen(this)));
			button(g, "MOVE GUIS", x + half + 6, y, half, 22, DopamineStyle.ORANGE,
					() -> minecraft.gui.setScreen(new PristineGuiPositionsScreen(this)));
			y += 26;
			button(g, "DONE", x, y, w, 22, DopamineStyle.GREEN, this::onClose);
			y += 28;
			drawStatus(g, centerX, y);
		} finally {
			endPop(g);
		}
	}
}
