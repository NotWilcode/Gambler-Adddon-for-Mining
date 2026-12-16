package dev.skysurveyor.addon.ui;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

import dev.skysurveyor.addon.ui.PristinePopupSettings.Effect;

/**
 * Hides dust (e.g. Divan Powder Coating on armor) that would be drawn on the crosshair, while leaving dust away from
 * the screen centre alone. First person only, dust-like particles only. The mining sparks are colored dust too, so
 * particles that {@link MiningEffects} creates itself are exempt (and only those).
 */
public final class CrosshairDustFilter {
	private static final Logger LOGGER = LoggerFactory.getLogger("surveyor-addon");
	/** Minimum half-angle of the clear cone, in degrees. */
	private static final double CLEAR_ANGLE_DEGREES = 6.0;
	/** Clear radius in blocks around the crosshair line; widens the cone for close particles (they draw big). */
	private static final double CLEAR_RADIUS_BLOCKS = 0.3;
	private static final double MIN_DISTANCE_SQ = 0.01;
	private static int createBudget = 6;
	private static int addBudget = 6;
	private static int tickBudget = 8;
	private static double lastAngle;

	private CrosshairDustFilter() {
	}

	private static boolean isDust(ParticleOptions options) {
		ParticleType<?> type = options.getType();
		return type == ParticleTypes.DUST || type == ParticleTypes.DUST_COLOR_TRANSITION
				|| type == ParticleTypes.ENTITY_EFFECT;
	}

	/** Hook 1: particle about to be created from its options. */
	public static boolean shouldHide(ParticleOptions options, double x, double y, double z) {
		if (MiningEffects.isSpawning() || !isDust(options)) return false;
		boolean hide = inCone(x, y, z);
		if (createBudget > 0) {
			createBudget--;
			log("createParticle", options.getType().toString(), hide);
		}
		return hide;
	}

	/** Hook 2: any particle about to be added to the engine, whatever created it. */
	public static boolean shouldHide(Particle particle) {
		if (MiningEffects.isSpawning()) {
			MiningEffects.noteCreated(particle);
			return false;
		}
		if (!particle.getClass().getSimpleName().contains("Dust")) return false;
		Vec3 c = particle.getBoundingBox().getCenter();
		boolean hide = inCone(c.x, c.y, c.z);
		if (addBudget > 0) {
			addBudget--;
			log("add", particle.getClass().getSimpleName(), hide);
		}
		return hide;
	}

	/** Hook 4 (after creation): remember particles that MiningEffects spawned so the per-tick check spares them. */
	public static void noteCreated(Object particle) {
		MiningEffects.noteCreated(particle);
	}

	/** Hook 3: a live particle each tick; dust that has drifted into the crosshair area is removed. */
	public static boolean shouldRemoveNow(Particle particle) {
		if (!particle.getClass().getSimpleName().contains("Dust") || MiningEffects.isOurs(particle)) return false;
		Vec3 c = particle.getBoundingBox().getCenter();
		boolean hide = inCone(c.x, c.y, c.z);
		if (hide && tickBudget > 0) {
			tickBudget--;
			log("tick", particle.getClass().getSimpleName(), true);
		}
		return hide;
	}

	private static void log(String hook, String what, boolean hide) {
		LOGGER.info("[crosshair-dust] hook={} particle={} hidden={} angleDeg={}", hook, what, hide,
				String.format("%.1f", lastAngle));
	}

	private static boolean inCone(double x, double y, double z) {
		if (!PristinePopupSettings.isOn(Effect.CROSSHAIR_DUST)) return false;
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || !client.options.getCameraType().isFirstPerson()) return false;

		Vec3 eye = client.player.getEyePosition(1.0f);
		double dx = x - eye.x;
		double dy = y - eye.y;
		double dz = z - eye.z;
		double distSq = dx * dx + dy * dy + dz * dz;
		if (distSq < MIN_DISTANCE_SQ) return true;

		double dist = Math.sqrt(distSq);
		Vec3 look = client.player.getViewVector(1.0f);
		double cos = Math.max(-1.0, Math.min(1.0, (dx * look.x + dy * look.y + dz * look.z) / dist));
		lastAngle = Math.toDegrees(Math.acos(cos));
		double limit = Math.max(CLEAR_ANGLE_DEGREES, Math.toDegrees(Math.atan(CLEAR_RADIUS_BLOCKS / dist)));
		return lastAngle <= limit;
	}
}
