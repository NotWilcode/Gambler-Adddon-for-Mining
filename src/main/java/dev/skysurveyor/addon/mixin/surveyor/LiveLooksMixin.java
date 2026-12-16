package dev.skysurveyor.addon.mixin.surveyor;

import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.skysurveyor.addon.override.LookOverride;
import dev.skysurveyor.hud.HudLayout.Box;
import dev.skysurveyor.hud.HudLook;
import dev.skysurveyor.looks.LiveLooks;

/**
 * Surveyor 0.30 has no add-on API for looks, so Gambler takes over the one entry point Surveyor draws its look through:
 * HUD box backgrounds and the scoreboard sidebar. While a Gambler look is selected every call here is answered by
 * {@link LookOverride}; otherwise Surveyor's own (Christmas) look runs untouched.
 * <p>
 * Injectors are not required, so if a Surveyor update moves one of these methods the override stops applying and Surveyor
 * keeps its own look.
 */
@Mixin(value = LiveLooks.class, remap = false)
public abstract class LiveLooksMixin {
	@Inject(method = "room", at = @At("HEAD"), cancellable = true)
	private void surveyor_addon$room(Box box, CallbackInfoReturnable<int[]> cir) {
		if (LookOverride.active()) cir.setReturnValue(LookOverride.room(box));
	}

	// Surveyor measures its boxes again whenever this changes
	@Inject(method = "version", at = @At("RETURN"), cancellable = true)
	private void surveyor_addon$version(CallbackInfoReturnable<Integer> cir) {
		cir.setReturnValue(cir.getReturnValueI() * 31 + LookOverride.version());
	}

	@Inject(method = "paint", at = @At("HEAD"), cancellable = true)
	private void surveyor_addon$paint(GuiGraphicsExtractor graphics, List<HudLook.Drawn> boxes, HudLook.Drawn only, boolean moving,
			CallbackInfo ci) {
		if (LookOverride.active() && LookOverride.paint(graphics, boxes, only)) ci.cancel();
	}

	@Inject(method = "boardHeader", at = @At("HEAD"), cancellable = true)
	private void surveyor_addon$boardHeader(int x0, int y0, int x1, int y1, int color, CallbackInfoReturnable<Boolean> cir) {
		if (LookOverride.active()) cir.setReturnValue(LookOverride.boardHeader(x0, y0, x1, y1, color));
	}

	@Inject(method = "boardLines", at = @At("HEAD"), cancellable = true)
	private void surveyor_addon$boardLines(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1,
			CallbackInfoReturnable<Boolean> cir) {
		if (LookOverride.active() || LookOverride.holdsHeader()) cir.setReturnValue(LookOverride.boardLines(graphics, x0, y0, x1, y1));
	}

	@Inject(method = "headerFallback", at = @At("HEAD"), cancellable = true)
	private void surveyor_addon$headerFallback(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (!LookOverride.holdsHeader()) return;
		LookOverride.headerFallback(graphics);
		ci.cancel();
	}
}
