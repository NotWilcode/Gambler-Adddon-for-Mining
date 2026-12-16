package dev.skysurveyor.addon.mixin.surveyor;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.skysurveyor.addon.override.LookOverride;
import dev.skysurveyor.hud.EntryTitleOverlay;

/** The Gambler shaft wheel replaces Surveyor's on-screen entry title while a Gambler look is selected. */
@Mixin(value = EntryTitleOverlay.class, remap = false)
public abstract class EntryTitleOverlayMixin {
	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void surveyor_addon$render(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
		if (LookOverride.active()) ci.cancel();
	}
}
