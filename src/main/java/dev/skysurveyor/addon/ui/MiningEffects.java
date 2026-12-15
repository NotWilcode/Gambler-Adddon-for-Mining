package dev.skysurveyor.addon.ui;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import dev.skysurveyor.addon.ui.PristinePopupSettings.Effect;

/**
 * World-space juice while you mine: sparks fly off the block you are hitting and build up the longer you stay on it,
 * then it bursts when the block changes (breaks). Purely client-side and cosmetic; it only watches the attack key and
 * the block under the crosshair, so it works the same on servers that fake the break animation.
 */
final class MiningEffects {
	private static final long STEP_MILLIS = 70;
	private static final long FULL_BUILDUP_MILLIS = 1_500;
	private static final long MIN_MINE_MILLIS = 120;
	private static final Random RANDOM = new Random();

	private static BlockPos target;
	private static BlockState targetState;
	private static long targetSince;
	private static long lastStep;

	private MiningEffects() {
	}

	/** Called once per rendered frame from {@link PristineEffects#tick(long)}. */
	static void onFrame(long now) {
		Minecraft client = Minecraft.getInstance();
		ClientLevel level = client.level;
		if (level == null || client.player == null || !PristinePopupSettings.isOn(Effect.MINING)) {
			target = null;
			return;
		}

		// Did the block we were hitting just change (break / turn to bedrock)? Burst, then forget it.
		if (target != null && targetState != null && level.getBlockState(target) != targetState) {
			if (now - targetSince >= MIN_MINE_MILLIS) burst(level, target, now);
			target = null;
			return;
		}

		boolean mining = client.gui.screen() == null && client.options.keyAttack.isDown()
				&& client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK;
		if (!mining) {
			target = null;
			return;
		}

		BlockHitResult hit = (BlockHitResult) client.hitResult;
		BlockPos pos = hit.getBlockPos();
		BlockState state = level.getBlockState(pos);
		if (state.isAir()) {
			target = null;
			return;
		}
		if (!pos.equals(target)) {
			target = pos.immutable();
			targetState = state;
			targetSince = now;
			lastStep = now;
			return;
		}
		if (now - lastStep < STEP_MILLIS) return;
		lastStep = now;

		float build = Math.min(1f, (now - targetSince) / (float) FULL_BUILDUP_MILLIS);
		sparkle(level, pos, hit.getDirection(), build);
	}

	/** Sparks off the face being hit, plus a thin ring of glints around the block that thickens with progress. */
	private static void sparkle(ClientLevel level, BlockPos pos, Direction face, float build) {
		int faceSparks = 1 + (int) (build * 3);
		for (int i = 0; i < faceSparks; i++) {
			double x = pos.getX() + 0.5 + face.getStepX() * 0.52 + (face.getStepX() == 0 ? RANDOM.nextDouble() - 0.5 : 0);
			double y = pos.getY() + 0.5 + face.getStepY() * 0.52 + (face.getStepY() == 0 ? RANDOM.nextDouble() - 0.5 : 0);
			double z = pos.getZ() + 0.5 + face.getStepZ() * 0.52 + (face.getStepZ() == 0 ? RANDOM.nextDouble() - 0.5 : 0);
			double speed = 0.04 + RANDOM.nextDouble() * 0.08;
			level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y, z, face.getStepX() * speed + (RANDOM.nextDouble() - 0.5) * 0.06,
					face.getStepY() * speed + RANDOM.nextDouble() * 0.05,
					face.getStepZ() * speed + (RANDOM.nextDouble() - 0.5) * 0.06);
		}

		int glints = 1 + (int) (build * 4);
		for (int i = 0; i < glints; i++) {
			double x = pos.getX() + RANDOM.nextDouble();
			double y = pos.getY() + RANDOM.nextDouble();
			double z = pos.getZ() + RANDOM.nextDouble();
			// push each glint out to a random surface of the block so they hug it instead of floating inside
			switch (RANDOM.nextInt(3)) {
				case 0 -> x = pos.getX() + (RANDOM.nextBoolean() ? -0.05 : 1.05);
				case 1 -> y = pos.getY() + (RANDOM.nextBoolean() ? -0.05 : 1.05);
				default -> z = pos.getZ() + (RANDOM.nextBoolean() ? -0.05 : 1.05);
			}
			level.addParticle(ParticleTypes.END_ROD, x, y, z, 0, 0.01 + build * 0.02, 0);
		}
		if (build > 0.6f && RANDOM.nextFloat() < 0.5f) {
			level.addParticle(ParticleTypes.CRIT, pos.getX() + RANDOM.nextDouble(), pos.getY() + 1.0,
					pos.getZ() + RANDOM.nextDouble(), 0, 0.15, 0);
		}
	}

	/** The block just broke: throw sparks and glints out in every direction. */
	private static void burst(ClientLevel level, BlockPos pos, long now) {
		for (int i = 0; i < 28; i++) {
			double dx = RANDOM.nextDouble() - 0.5;
			double dy = RANDOM.nextDouble() - 0.5;
			double dz = RANDOM.nextDouble() - 0.5;
			double length = Math.max(0.2, Math.sqrt(dx * dx + dy * dy + dz * dz));
			double speed = 0.12 + RANDOM.nextDouble() * 0.2;
			level.addParticle(i % 3 == 0 ? ParticleTypes.CRIT : ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5 + dx,
					pos.getY() + 0.5 + dy, pos.getZ() + 0.5 + dz, dx / length * speed, dy / length * speed + 0.04,
					dz / length * speed);
		}
		for (int i = 0; i < 10; i++) {
			level.addParticle(ParticleTypes.END_ROD, pos.getX() + RANDOM.nextDouble(), pos.getY() + RANDOM.nextDouble(),
					pos.getZ() + RANDOM.nextDouble(), (RANDOM.nextDouble() - 0.5) * 0.1, 0.05 + RANDOM.nextDouble() * 0.08,
					(RANDOM.nextDouble() - 0.5) * 0.1);
		}
		if (PristinePopupSettings.isOn(Effect.SOUNDS)) {
			Minecraft.getInstance().getSoundManager().play(
					net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_BREAK, 1.2f, 0.5f));
		}
	}
}
