package dev.skysurveyor.addon.ui;

import java.util.Locale;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class PristinePopupSettingsScreen extends Screen {
	private static final int PANEL_WIDTH = 320;
	private static final int PANEL_HEIGHT = 300;
	private final Screen parent;
	private String saveStatus = "";

	public PristinePopupSettingsScreen(Screen parent) {
		super(Component.literal("Pristine Popup Settings"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int center = width / 2;
		int top = (height - PANEL_HEIGHT) / 2;
		addRenderableWidget(button("-", center + 8, top + 42, () -> changeNumberScale(-0.5f)));
		addRenderableWidget(button("+", center + 92, top + 42, () -> changeNumberScale(0.5f)));
		addRenderableWidget(button("-", center + 8, top + 64, () -> changeNameScale(-0.25f)));
		addRenderableWidget(button("+", center + 92, top + 64, () -> changeNameScale(0.25f)));
		addRenderableWidget(button("-", center + 8, top + 86, () -> changeDuration(-250)));
		addRenderableWidget(button("+", center + 92, top + 86, () -> changeDuration(250)));
		addRenderableWidget(toggleButton(center, top + 108, () -> toggleGemstoneName()));
		addRenderableWidget(Button.builder(Component.literal("Next"), widget -> cycleColor())
				.bounds(center + 55, top + 130, 75, 18).build());
		addRenderableWidget(toggleButton(center, top + 152, () -> toggleMatchGemstoneColor()));
		addRenderableWidget(toggleButton(center, top + 174, () -> toggleGemstoneIcon()));
		addRenderableWidget(toggleButton(center, top + 196, () -> toggleBackground()));
		addRenderableWidget(Button.builder(Component.literal("More effects..."),
				widget -> minecraft.gui.setScreen(new PristineEffectsScreen(this)))
				.bounds(center - 125, top + 220, 120, 18).build());
		addRenderableWidget(Button.builder(Component.literal("Move GUIs..."),
				widget -> minecraft.gui.setScreen(new PristineGuiPositionsScreen(this)))
				.bounds(center + 5, top + 220, 120, 18).build());
		addRenderableWidget(Button.builder(Component.literal("Done"), widget -> onClose())
				.bounds(center - 50, top + 276, 100, 18).build());
	}

	private Button button(String label, int x, int y, Runnable action) {
		return Button.builder(Component.literal(label), widget -> action.run()).bounds(x, y, 26, 18).build();
	}

	private Button toggleButton(int center, int y, Runnable action) {
		return Button.builder(Component.literal("Toggle"), widget -> action.run()).bounds(center + 48, y, 82, 18).build();
	}

	private void changeNumberScale(float amount) {
		PristinePopupSettings.adjustNumberScale(amount);
		updateSaveStatus();
	}

	private void changeNameScale(float amount) {
		PristinePopupSettings.adjustNameScale(amount);
		updateSaveStatus();
	}

	private void changeDuration(int amount) {
		PristinePopupSettings.adjustDuration(amount);
		updateSaveStatus();
	}

	private void toggleGemstoneName() {
		PristinePopupSettings.toggleGemstoneName();
		updateSaveStatus();
	}

	private void toggleBackground() {
		PristinePopupSettings.toggleBackground();
		updateSaveStatus();
	}

	private void toggleMatchGemstoneColor() {
		PristinePopupSettings.toggleMatchGemstoneColor();
		updateSaveStatus();
	}

	private void toggleGemstoneIcon() {
		PristinePopupSettings.toggleGemstoneIcon();
		updateSaveStatus();
	}

	private void cycleColor() {
		PristinePopupSettings.cycleColor();
		updateSaveStatus();
	}

	private void updateSaveStatus() {
		saveStatus = PristinePopupSettings.save() ? "Saved" : "Save failed; see latest.log";
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		int panelWidth = Math.min(PANEL_WIDTH, width - 16);
		int left = (width - panelWidth) / 2;
		int top = (height - PANEL_HEIGHT) / 2;
		CasinoStyle.cabinet(graphics, left, top, panelWidth, PANEL_HEIGHT, 1f);
		CasinoStyle.bulbRow(graphics, left + 14, top + 4, panelWidth - 28, CasinoStyle.millis(), 180, 1f);
		CasinoStyle.fill(graphics, left + 14, top + 10, panelWidth - 28, 22, 0xFF781D22, 1f);
		graphics.centeredText(font, "PRISTINE POPUPS", width / 2, top + 17, CasinoStyle.PALE_GOLD);
		CasinoStyle.fill(graphics, left + 12, top + 47 - 3, panelWidth - 24, 19, 0xFF10251D, 1f);
		graphics.text(font, "Number size: " + String.format(Locale.ROOT, "%.1fx", PristinePopupSettings.numberScale()),
				left + 10, top + 47, 0xFFFFFFFF, true);
		CasinoStyle.fill(graphics, left + 12, top + 69 - 3, panelWidth - 24, 19, 0xFF10251D, 1f);
		graphics.text(font, "Name size: " + String.format(Locale.ROOT, "%.2fx", PristinePopupSettings.nameScale()),
				left + 10, top + 69, 0xFFFFFFFF, true);
		CasinoStyle.fill(graphics, left + 12, top + 91 - 3, panelWidth - 24, 19, 0xFF10251D, 1f);
		graphics.text(font, "Duration: " + String.format(Locale.ROOT, "%.2fs",
				PristinePopupSettings.durationMillis() / 1000.0), left + 10, top + 91, 0xFFFFFFFF, true);
		CasinoStyle.fill(graphics, left + 12, top + 113 - 3, panelWidth - 24, 19, 0xFF10251D, 1f);
		graphics.text(font, "Show name: " + onOff(PristinePopupSettings.showGemstoneName()), left + 10, top + 113, 0xFFFFFFFF, true);
		CasinoStyle.fill(graphics, left + 12, top + 135 - 3, panelWidth - 24, 19, 0xFF10251D, 1f);
		graphics.text(font, "Color: " + PristinePopupSettings.colorName(), left + 10, top + 135, 0xFFFFFFFF, true);
		graphics.fill(width / 2 + 38, top + 133, width / 2 + 49, top + 144, PristinePopupSettings.selectedColor());
		graphics.outline(width / 2 + 38, top + 133, 11, 11, 0xFFFFFFFF);
		CasinoStyle.fill(graphics, left + 12, top + 157 - 3, panelWidth - 24, 19, 0xFF10251D, 1f);
		graphics.text(font, "Match gemstone color: " + onOff(PristinePopupSettings.matchGemstoneColor()),
				left + 10, top + 157, 0xFFFFFFFF, true);
		CasinoStyle.fill(graphics, left + 12, top + 179 - 3, panelWidth - 24, 19, 0xFF10251D, 1f);
		graphics.text(font, "Show gemstone icon: " + onOff(PristinePopupSettings.showGemstoneIcon()),
				left + 10, top + 179, 0xFFFFFFFF, true);
		CasinoStyle.fill(graphics, left + 12, top + 201 - 3, panelWidth - 24, 19, 0xFF10251D, 1f);
		graphics.text(font, "Show background: " + onOff(PristinePopupSettings.showBackground()), left + 10, top + 201, 0xFFFFFFFF, true);
		graphics.centeredText(font, saveStatus, width / 2, top + 242,
				saveStatus.startsWith("Save failed") ? 0xFFFF7777 : 0xFF9FE0A7);
		super.extractRenderState(graphics, mouseX, mouseY, delta);
	}

	private static String onOff(boolean enabled) {
		return enabled ? "On" : "Off";
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
