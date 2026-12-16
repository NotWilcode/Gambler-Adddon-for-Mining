package dev.skysurveyor.addon.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;

import dev.skysurveyor.addon.ui.CrosshairDustFilter;

/** Two hooks so dust is caught whichever way it reaches the engine; require = 0 so a rename can't crash the game. */
@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {
	@Inject(method = "createParticle", at = @At("HEAD"), cancellable = true, require = 0)
	private void surveyorAddon$hideOnCreate(ParticleOptions options, double x, double y, double z, double vx,
			double vy, double vz, CallbackInfoReturnable<Particle> cir) {
		if (CrosshairDustFilter.shouldHide(options, x, y, z)) cir.setReturnValue(null);
	}

	@Inject(method = "createParticle", at = @At("RETURN"), require = 0)
	private void surveyorAddon$noteCreated(ParticleOptions options, double x, double y, double z, double vx,
			double vy, double vz, CallbackInfoReturnable<Particle> cir) {
		CrosshairDustFilter.noteCreated(cir.getReturnValue());
	}

	@Inject(method = "add(Lnet/minecraft/client/particle/Particle;)V", at = @At("HEAD"), cancellable = true,
			require = 0)
	private void surveyorAddon$hideOnAdd(Particle particle, CallbackInfo ci) {
		if (CrosshairDustFilter.shouldHide(particle)) ci.cancel();
	}

	/** Dust spawns around the body and drifts across the crosshair, so also check live particles every tick. */
	@Inject(method = "tickParticle", at = @At("HEAD"), require = 0)
	private void surveyorAddon$removeDriftedDust(Particle particle, CallbackInfo ci) {
		if (CrosshairDustFilter.shouldRemoveNow(particle)) particle.remove();
	}
}
