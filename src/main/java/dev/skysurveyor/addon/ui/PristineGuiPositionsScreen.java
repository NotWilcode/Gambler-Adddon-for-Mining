package dev.skysurveyor.addon.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import dev.skysurveyor.addon.ui.PristinePopupSettings.GuiPosition;

public final class PristineGuiPositionsScreen extends Screen {
	private static final int PANEL_WIDTH = 430;
	private static final int PANEL_HEIGHT = 292;
	private static final int ROW_START = 48;
	private static final int ROW_HEIGHT = 29;
	private final Screen parent;
	private String saveStatus = "";

	public PristineGuiPositionsScreen(Screen parent) {
		super(Component.literal("Move GUIs"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int center = width / 2;
		int left = center - PANEL_WIDTH / 2;
		int top = (height - PANEL_HEIGHT) / 2;
		GuiPosition[] positions = GuiPosition.values();
		for (int i = 0; i < positions.length; i++) {
			GuiPosition position = positions[i];
			int y = top + ROW_START + i * ROW_HEIGHT;
			addRenderableWidget(offsetButton("-X", left + 218, y, position, -10, 0));
			addRenderableWidget(offsetButton("+X", left + 260, y, position, 10, 0));
			addRenderableWidget(offsetButton("-Y", left + 302, y, position, 0, -10));
			addRenderableWidget(offsetButton("+Y", left + 344, y, position, 0, 10));
		}
		addRenderableWidget(Button.builder(Component.literal("Done"), widget -> onClose())
				.bounds(center - 50, top + 258, 100, 18).build());
	}

	private Button offsetButton(String label, int x, int y, GuiPosition position, int deltaX, int deltaY) {
		return Button.builder(Component.literal(label), widget -> {
			PristinePopupSettings.adjustGuiPosition(position, deltaX, deltaY);
			saveStatus = PristinePopupSettings.save() ? "Saved" : "Save failed; see latest.log";
		}).bounds(x, y, 38, 18).build();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		int panelWidth = Math.min(PANEL_WIDTH, width - 16);
		int left = (width - panelWidth) / 2;
		int top = (height - PANEL_HEIGHT) / 2;
		graphics.fill(left - 2, top - 2, left + panelWidth + 2, top + PANEL_HEIGHT + 2, 0xA0000000);
		graphics.fill(left, top, left + panelWidth, top + PANEL_HEIGHT, 0xFF14251F);
		graphics.outline(left, top, panelWidth, PANEL_HEIGHT, 0xFFFFC84A);
		graphics.centeredText(font, title, width / 2, top + 14, 0xFFFFE7A0);
		graphics.text(font, "Move in 10-pixel steps; positive X is right and positive Y is down.",
				left + 10, top + 29, 0xFFFFFFFF, true);

		GuiPosition[] positions = GuiPosition.values();
		for (int i = 0; i < positions.length; i++) {
			GuiPosition position = positions[i];
			int y = top + ROW_START + i * ROW_HEIGHT + 5;
			graphics.text(font, position.label(), left + 10, y, 0xFFFFFFFF, true);
			graphics.text(font, "X " + PristinePopupSettings.guiOffsetX(position) + "  Y "
					+ PristinePopupSettings.guiOffsetY(position), left + 142, y, 0xFFFFE7A0, true);
		}
		graphics.centeredText(font, saveStatus, width / 2, top + 238,
				saveStatus.startsWith("Save failed") ? 0xFFFF7777 : 0xFF9FE0A7);
		super.extractRenderState(graphics, mouseX, mouseY, delta);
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
