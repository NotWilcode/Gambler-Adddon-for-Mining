package dev.skysurveyor.addon.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import dev.skysurveyor.data.ShaftNames;
import dev.skysurveyor.hud.EntryShaft;

/** Everything the shaft-entry slot machine needs for one frame. Gambler's own, so it does not depend on a Surveyor add-on API. */
public record EntryContext(GuiGraphicsExtractor graphics, Font font, EntryShaft shaft, ShaftNames names, boolean corpsesKnown,
		long elapsedMillis, boolean verdictEnabled, float alpha) {
}
