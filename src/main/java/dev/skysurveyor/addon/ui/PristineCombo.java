package dev.skysurveyor.addon.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import java.util.Random;

// Streak of procs where each one lands within WINDOW_MILLIS of the previous.
final class PristineCombo {
	static final long WINDOW_MILLIS = 10_000;
	private static final int GOLD = 0xFFFFC84A;
	private static final int RED = 0xFFFF2A2A;
	private static final int[] COMBO_THRESHOLDS = {3, 6, 10, 15, 20};

	private int count;
	private long lastHit;

	/** Registers a proc and returns the new streak length. */
	int hit(long now) {
		if (count > 0 && now - lastHit >= WINDOW_MILLIS) count = 0;
		count++;
		lastHit = now;
		return count;
	}

	void triggerBonus(int newCombo, long now) {
		for (int threshold : COMBO_THRESHOLDS) {
			if (newCombo == threshold) {
				triggerBonusForThreshold(threshold, now);
			}
		}
	}

	private void triggerBonusForThreshold(int threshold, long now) {
		switch(threshold) {
			case 3:
				// Small reward - screen flash
				PristineEffects.triggerFlash(0.5f, now);
				playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.2f, 1.0f);
				break;
			case 6:
				// Medium reward - fanfare + particles
				PristineEffects.triggerShake(3.0f, 450, now);
				playSound(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.5f, 1.0f);
				spawnComboParticles(now, threshold);
				break;
			case 10:
				// Big reward - screen shake + big text
				PristineEffects.triggerFlash(1.0f, now);
				playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.5f, 1.0f);
				spawnComboParticles(now, threshold * 2); // More particles
				break;
			case 15:
				// Mega reward - full celebration
				PristineEffects.triggerFlash(1.0f, now);
				PristineEffects.triggerShake(5.0f, 600, now);
				playSound(SoundEvents.PLAYER_LEVELUP, 1.2f, 1.0f);
				spawnComboParticles(now, threshold * 3); // Even more particles
				break;
			case 20:
				// Legendary reward - fireworks!
				PristineEffects.triggerFlash(1.5f, now);
				PristineEffects.triggerShake(7.0f, 800, now);
				playSound(SoundEvents.FIREWORK_ROCKET_BLAST, 2.0f, 1.0f);
				spawnComboParticles(now, threshold * 4); // Massive particles
				break;
		}
	}

	private void playSound(SoundEvent sound, float pitch, float volume) {
		if (!PristinePopupSettings.isOn(PristinePopupSettings.Effect.SOUNDS)) return;
		Minecraft.getInstance().getSoundManager()
			.play(SimpleSoundInstance.forUI(sound, pitch, volume));
	}

	private void spawnComboParticles(long now, int particleCount) {
		Random random = new Random();
		int centerX = Minecraft.getInstance().getWindow().getGuiScaledWidth() / 2;
		int centerY = Minecraft.getInstance().getWindow().getGuiScaledHeight() / 2;

		for (int i = 0; i < particleCount; i++) {
			float angle = random.nextFloat() * (float)Math.PI * 2;
			float distance = random.nextFloat() * 100;
			float px = centerX + (float)Math.cos(angle) * distance;
			float py = centerY + (float)Math.sin(angle) * distance;
			
			// Create particle with velocity toward center
			float vx = (centerX - px) / 100f;
			float vy = (centerY - py) / 100f;
			
			PristineEffects.spawnParticles(px, py, px, py, 1,
				color(3 + i/5), false, 2.0f + random.nextFloat() * 2.0f, now);
		}
	}

	boolean active(long now) {
		return count > 0 && now - lastHit < WINDOW_MILLIS;
	}

	int count(long now) {
		return active(now) ? count : 0;
	}

	/** Returns the final length of a streak that just ran out (once), otherwise 0. */
	int takeExpired(long now) {
		if (count > 0 && now - lastHit >= WINDOW_MILLIS) {
			int ended = count;
			count = 0;
			return ended;
		}
		return 0;
	}

	/** 1 when the streak was just extended, falling to 0 as it runs out. */
	float remaining(long now) {
		if (!active(now)) return 0f;
		return 1f - (now - lastHit) / (float) WINDOW_MILLIS;
	}

	/** One semitone higher per combo step, like collecting Mario coins. */
	static float pitch(int combo) {
		int steps = Math.max(0, combo - 1);
		return (float) Math.min(2.0, 0.7 * Math.pow(2.0, steps / 12.0));
	}

	static float scale(int combo) {
		return Math.min(2.5f, 1f + 0.15f * Math.max(0, combo - 1));
	}

	static int color(int combo) {
		return PristineMotion.lerpColor(GOLD, RED, Math.max(0, combo - 1) / 9f);
	}
}