package dev.skysurveyor.addon;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

import dev.skysurveyor.Surveyor;
import dev.skysurveyor.addon.ui.EntryContext;
import dev.skysurveyor.addon.ui.ShaftEntryOverlay;
import dev.skysurveyor.data.FossilSpots;
import dev.skysurveyor.data.ItemNames;
import dev.skysurveyor.data.ShaftNames;
import dev.skysurveyor.hud.EntryShaft;
import dev.skysurveyor.hud.EntryTitleOverlay;
import dev.skysurveyor.hud.HudValue;
import dev.skysurveyor.hud.HudValue.Range;
import dev.skysurveyor.settings.EntryTitleSettings;

public final class SurveyorIntegration {
	private SurveyorIntegration() {
	}

	public static void initialize() {
		SurveyorBridge.install(
				() -> Surveyor.HUD.data().number(HudValue.COINS, Range.SESSION, false),
				gemstone -> ItemNames.current().icon(gemstone).strip());
		HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT,
				Identifier.fromNamespaceAndPath("surveyor_addon", "surveyor_shaft_wheel"),
				(graphics, delta) -> drawShaftWheel(graphics, Minecraft.getInstance().font));
	}

	private static void drawShaftWheel(GuiGraphicsExtractor graphics, Font font) {
		Minecraft client = Minecraft.getInstance();
		if (client.gui.hud.isHidden()) return;
		var shaft = Surveyor.TRACKER.currentShaft();
		if (shaft == null) return;

		long elapsed = System.currentTimeMillis() - shaft.enteredAt();
		EntryTitleSettings settings = Surveyor.SETTINGS.get().entryTitle();
		String verdict = shaft.corpses().isEmpty() ? null : EntryTitleOverlay.verdict(Surveyor.GUIDE, shaft, settings);
		EntryShaft facts = EntryShaft.atEntry(shaft, FossilSpots.defaults()::has,
				Surveyor.SHAFT_EVENTS.current(), EntryTitleOverlay.fiesta(Surveyor.fiestaState()), verdict);
		ShaftEntryOverlay.draw(new EntryContext(graphics, font, facts, ShaftNames.defaults(),
				corpsesKnown(shaft), elapsed, settings.isVerdict(), 1f));
	}

	// Surveyor 0.30 only sets a shaft's corpses once the tab list's corpse widget has been read
	private static boolean corpsesKnown(dev.skysurveyor.detection.Shaft shaft) {
		return !shaft.corpses().isEmpty();
	}
}
