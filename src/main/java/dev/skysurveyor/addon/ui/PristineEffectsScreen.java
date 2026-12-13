package dev.skysurveyor.addon.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import dev.skysurveyor.addon.ui.PristinePopupSettings.Effect;

public final class PristineEffectsScreen extends Screen {
	private static final int PANEL_WIDTH = 320;
	private static final int PANEL_HEIGHT = 246;
	private static final int ROW_HEIGHT = 22;
	private static final int FIRST_ROW_Y = 34;
	private static final int TEST_Y = 150;
	private static final int RECORDS_Y = 174;
	private static final int STATUS_Y = 208;
	private static final int DONE_Y = 220;
	private final Screen parent;
	private String saveStatus = "";

	public PristineEffectsScreen(Screen parent) {
		super(Component.literal("Pristine Effects"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int center = width / 2;
		int top = (height - PANEL_HEIGHT) / 2;
		Effect[] effects = Effect.values();
		for (int i = 0; i < effects.length; i++) {
			Effect effect = effects[i];
			int x = center - 150 + (i % 2) * 152;
			int y = top + FIRST_ROW_Y + (i / 2) * ROW_HEIGHT;
			addRenderableWidget(Button.builder(label(effect), widget -> {
				PristinePopupSettings.toggle(effect);
				widget.setMessage(label(effect));
				saveStatus = PristinePopupSettings.save() ? "Saved" : "Save failed; see latest.log";
			}).bounds(x, y, 148, 18).build());
		}
		int testY = top + TEST_Y;
		addRenderableWidget(Button.builder(Component.literal("Test small"),
				widget -> PristineRewardPopups.preview("Flawed Jade Gemstone", 40))
				.bounds(center - 150, testY, 98, 18).build());
		addRenderableWidget(Button.builder(Component.literal("Test huge"),
				widget -> PristineRewardPopups.preview("Perfect Ruby Gemstone", 2_500))
				.bounds(center - 49, testY, 98, 18).build());
		addRenderableWidget(Button.builder(Component.literal("Test milestone"),
				widget -> PristineEffects.previewMilestone())
				.bounds(center + 52, testY, 98, 18).build());
		addRenderableWidget(Button.builder(Component.literal("Done"), widget -> onClose())
				.bounds(center - 50, top + DONE_Y, 100, 18).build());
	}

	private static Component label(Effect effect) {
		return Component.literal(effect.label() + ": " + (PristinePopupSettings.isOn(effect) ? "On" : "Off"));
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

		PristineRecords records = PristineEffects.records();
		String bestProc = records.bestProc() > 0
				? records.bestProcGem() + " x" + PristineEffects.format(records.bestProc())
				: "none yet";
		graphics.text(font, "Best proc: " + bestProc, left + 10, top + RECORDS_Y, 0xFFFFE7A0, true);
		graphics.text(font, "Best combo: x" + records.bestCombo() + "   Best coins/hr: "
				+ PristineMilestones.compact(records.bestCoinsPerHour()), left + 10, top + RECORDS_Y + 11, 0xFFFFE7A0, true);
		graphics.text(font, "Pristines found: " + PristineEffects.format(records.totalPristines()), left + 10,
				top + RECORDS_Y + 22, 0xFFFFE7A0, true);
		graphics.centeredText(font, saveStatus, width / 2, top + STATUS_Y,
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
