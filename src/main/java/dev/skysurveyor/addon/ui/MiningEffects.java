package dev.skysurveyor.addon.ui;

import java.util.Collections;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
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

	// ---- tuning: change these to taste ---------------------------------------------------------------------------
	/** Particle size. Vanilla redstone dust is 1.0; smaller is finer. */
	private static final float SPARK_SIZE = 0.4f;
	private static final float GLINT_SIZE = 0.3f;
	/** Dust drifts at a tenth of the velocity it is given, so speeds are multiplied to keep the old feel. */
	private static final double DUST_SPEED = 4.0;
	/** Color for blocks that are not a gemstone: the block's own map color. Set to false for gold instead. */
	private static final boolean TINT_PLAIN_BLOCKS = true;
	private static final int FALLBACK_COLOR = 0xFFC84A;

	private static BlockPos target;
	private static BlockState targetState;
	private static long targetSince;
	private static long lastStep;
	private static int targetColor = FALLBACK_COLOR;
	/** True only while this class is inside its own addParticle call, so the crosshair filter can tell ours apart. */
	private static boolean spawning;
	/** Live particles we created (weak, so finished particles drop out on their own). */
	private static final Set<Object> OURS = Collections.newSetFromMap(new WeakHashMap<>());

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
			targetColor = colorFor(level, pos, state);
			targetSince = now;
			lastStep = now;
			return;
		}
		if (now - lastStep < STEP_MILLIS) return;
		lastStep = now;

		float build = Math.min(1f, (now - targetSince) / (float) FULL_BUILDUP_MILLIS);
		sparkle(level, pos, hit.getDirection(), build);
	}

	/**
	 * Gemstones are stained glass on SkyBlock, so the glass color picks the gem (ruby red, jade lime, ...) and the
	 * particles use the same colors as the reward popups. Anything else uses its map color.
	 */
	private static int colorFor(ClientLevel level, BlockPos pos, BlockState state) {
		String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
		String gem = gemFor(id);
		if (gem != null) return PristineRewardPopups.gemstoneColor(gem) & 0xFFFFFF;
		return TINT_PLAIN_BLOCKS ? state.getMapColor(level, pos).col & 0xFFFFFF : FALLBACK_COLOR;
	}

	/** Which gemstone a block id stands for, or null. Edit this table if a gem uses a different glass color. */
	static String gemFor(String blockId) {
		int glass = blockId.indexOf("_stained_glass");
		if (glass < 0) return null;
		String dye = blockId.substring(blockId.indexOf(':') + 1, glass);
		return switch (dye) {
			case "red" -> "ruby";
			case "orange" -> "amber";
			case "yellow" -> "topaz";
			case "lime" -> "jade";
			case "light_blue" -> "sapphire";
			case "purple" -> "amethyst";
			case "magenta" -> "jasper";
			case "white" -> "opal";
			case "blue", "cyan" -> "aquamarine";
			case "brown" -> "citrine";
			case "black" -> "onyx";
			case "green" -> "peridot";
			default -> null;
		};
	}

	/** True while one of our own particles is being created. */
	static boolean isSpawning() {
		return spawning;
	}

	/** Remembers a particle that was created while {@link #isSpawning()}. */
	static void noteCreated(Object particle) {
		if (particle != null && spawning) OURS.add(particle);
	}

	static boolean isOurs(Object particle) {
		return OURS.contains(particle);
	}

	private static void emit(ClientLevel level, ParticleOptions options, double x, double y, double z, double vx,
			double vy, double vz) {
		spawning = true;
		try {
			level.addParticle(options, x, y, z, vx, vy, vz);
		} finally {
			spawning = false;
		}
	}

	private static DustParticleOptions spark(float size) {
		return new DustParticleOptions(0xFF000000 | targetColor, size);
	}

	/** Starts near-white and settles into the gem color, so it reads as a glint. */
	private static DustColorTransitionOptions glint() {
		int bright = DopamineStyle.mix(0xFF000000 | targetColor, 0xFFFFFFFF, 0.7f) & 0xFFFFFF;
		return new DustColorTransitionOptions(0xFF000000 | bright, 0xFF000000 | targetColor, GLINT_SIZE);
	}

	/** Sparks off the face being hit, plus a thin ring of glints around the block that thickens with progress. */
	private static void sparkle(ClientLevel level, BlockPos pos, Direction face, float build) {
		int faceSparks = 1 + (int) (build * 3);
		for (int i = 0; i < faceSparks; i++) {
			double x = pos.getX() + 0.5 + face.getStepX() * 0.52 + (face.getStepX() == 0 ? RANDOM.nextDouble() - 0.5 : 0);
			double y = pos.getY() + 0.5 + face.getStepY() * 0.52 + (face.getStepY() == 0 ? RANDOM.nextDouble() - 0.5 : 0);
			double z = pos.getZ() + 0.5 + face.getStepZ() * 0.52 + (face.getStepZ() == 0 ? RANDOM.nextDouble() - 0.5 : 0);
			double speed = (0.04 + RANDOM.nextDouble() * 0.08) * DUST_SPEED;
			emit(level, spark(SPARK_SIZE), x, y, z,
					face.getStepX() * speed + (RANDOM.nextDouble() - 0.5) * 0.06 * DUST_SPEED,
					face.getStepY() * speed + RANDOM.nextDouble() * 0.05 * DUST_SPEED,
					face.getStepZ() * speed + (RANDOM.nextDouble() - 0.5) * 0.06 * DUST_SPEED);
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
			emit(level, glint(), x, y, z, 0, (0.01 + build * 0.02) * DUST_SPEED, 0);
		}
		if (build > 0.6f && RANDOM.nextFloat() < 0.5f) {
			emit(level, spark(SPARK_SIZE), pos.getX() + RANDOM.nextDouble(), pos.getY() + 1.0,
					pos.getZ() + RANDOM.nextDouble(), 0, 0.15 * DUST_SPEED, 0);
		}
	}

	/** The block just broke: throw sparks and glints out in every direction. */
	private static void burst(ClientLevel level, BlockPos pos, long now) {
		for (int i = 0; i < 28; i++) {
			double dx = RANDOM.nextDouble() - 0.5;
			double dy = RANDOM.nextDouble() - 0.5;
			double dz = RANDOM.nextDouble() - 0.5;
			double length = Math.max(0.2, Math.sqrt(dx * dx + dy * dy + dz * dz));
			double speed = (0.12 + RANDOM.nextDouble() * 0.2) * DUST_SPEED;
			emit(level, i % 3 == 0 ? glint() : spark(SPARK_SIZE), pos.getX() + 0.5 + dx, pos.getY() + 0.5 + dy,
					pos.getZ() + 0.5 + dz, dx / length * speed, dy / length * speed + 0.04 * DUST_SPEED,
					dz / length * speed);
		}
		for (int i = 0; i < 10; i++) {
			emit(level, glint(), pos.getX() + RANDOM.nextDouble(), pos.getY() + RANDOM.nextDouble(),
					pos.getZ() + RANDOM.nextDouble(), (RANDOM.nextDouble() - 0.5) * 0.1 * DUST_SPEED,
					(0.05 + RANDOM.nextDouble() * 0.08) * DUST_SPEED, (RANDOM.nextDouble() - 0.5) * 0.1 * DUST_SPEED);
		}
		if (PristinePopupSettings.isOn(Effect.SOUNDS)) {
			Minecraft.getInstance().getSoundManager().play(
					net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_BREAK, 1.2f, 0.5f));
		}
	}
}
