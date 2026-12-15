package dev.skysurveyor.addon.mining;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import dev.skysurveyor.addon.ui.PristineEffects;
import dev.skysurveyor.addon.ui.PristineRewardPopups.Reward;

public final class MiningChallenges {
	private static final List<Challenge> AVAILABLE_CHALLENGES = new ArrayList<>();
	static {
		AVAILABLE_CHALLENGES.add(new Challenge("Ruby Frenzy", "Find 5 Ruby ores in a row", "Ruby", 5));
		AVAILABLE_CHALLENGES.add(new Challenge("Sapphire Rush", "Find 10 Sapphires total", "Sapphire", 10));
		AVAILABLE_CHALLENGES.add(new Challenge("Amber Bonanza", "Find 8 Amber ores", "Amber", 8));
		AVAILABLE_CHALLENGES.add(new Challenge("Topaz Treasure", "Find 6 Topaz ores", "Topaz", 6));
	}

	private static Challenge activeChallenge = null;
	private static long challengeStartTime = 0;
	private static boolean challengeAnnounced = false;

	static {
		// Schedule first challenge to start after 1 minute of play
		Minecraft.getInstance().execute(() -> {
			if (Minecraft.getInstance().player != null) {
				scheduleNextChallenge(60_000); // Start first challenge after 1 minute
			}
		});
	}

	private static class Challenge {
		final String title;
		final String description;
		final String gemstone;
		final int targetCount;
		int currentCount = 0;

		Challenge(String title, String description, String gemstone, int targetCount) {
			this.title = title;
			this.description = description;
			this.gemstone = gemstone;
			this.targetCount = targetCount;
		}

		boolean isRelevant(Reward reward) {
			return gemstone.equalsIgnoreCase(reward.gemstone());
		}

		int addProgress(Reward reward) {
			if (isRelevant(reward)) {
				currentCount++;
				return currentCount;
			}
			return 0;
		}

		boolean isComplete() {
			return currentCount >= targetCount;
		}

		String getProgressText() {
			return currentCount + "/" + targetCount + " " + gemstone + " ores";
		}
	}

	public static void checkChallengeProgress(Reward reward) {
		if (activeChallenge == null || challengeStartTime <= 0) return;

		long now = System.currentTimeMillis();
		if (!challengeAnnounced && now - challengeStartTime > 5_000) { // Announce after 5 seconds
			PristineEffects.enqueue(new PristineEffects.BannerSpec("challenge:start", 
				activeChallenge.title, activeChallenge.description, 
				0xFFFFC84A, false, 3_000));
			challengeAnnounced = true;
		}

		if (activeChallenge.isRelevant(reward)) {
			int progress = activeChallenge.addProgress(reward);
			
			// Update challenge banner with progress
			if (progress < activeChallenge.targetCount) {
				PristineEffects.enqueue(new PristineEffects.BannerSpec("challenge:progress", 
					activeChallenge.title, "Progress: " + activeChallenge.getProgressText(),
					0xFF55D795, false, 2_000));
			}

			if (activeChallenge.isComplete()) {
				completeChallenge();
			}
		}
	}

	private static void completeChallenge() {
		if (activeChallenge == null) return;

		// Big celebration!
		PristineEffects.enqueue(new PristineEffects.BannerSpec("challenge:complete", 
			"CHALLENGE COMPLETE!", activeChallenge.title + " achieved!",
			0xFFFFC84A, false, 3_000));
		
		// Play celebration sound
		Minecraft.getInstance().getSoundManager()
			.play(SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.5f, 1.0f));
		
		// Spawn particles
		PristineEffects.spawnParticles(
			Minecraft.getInstance().getWindow().getGuiScaledWidth() / 2.0f,
			Minecraft.getInstance().getWindow().getGuiScaledHeight() / 2.0f,
			Minecraft.getInstance().getWindow().getGuiScaledWidth() / 2.0f,
			Minecraft.getInstance().getWindow().getGuiScaledHeight() / 2.0f,
			50, 0xFFFFC84A, true, 1.5f, System.currentTimeMillis());

		// Reset for next challenge
		activeChallenge = null;
		challengeStartTime = 0;
		challengeAnnounced = false;
		
		// Schedule next challenge after delay
		scheduleNextChallenge(30_000); // 30 seconds cooldown
	}

	private static void scheduleNextChallenge(long delayMillis) {
		Minecraft.getInstance().execute(() -> {
			if (Minecraft.getInstance().player != null) {
				new java.util.Timer().schedule(new java.util.TimerTask() {
					@Override
					public void run() {
						Minecraft.getInstance().execute(() -> startRandomChallenge());
					}
				}, delayMillis);
			}
		});
	}

	private static void startRandomChallenge() {
		if (activeChallenge != null) return;

		// Pick a random challenge
		Random random = new Random();
		int index = random.nextInt(AVAILABLE_CHALLENGES.size());
		activeChallenge = AVAILABLE_CHALLENGES.get(index);
		challengeStartTime = System.currentTimeMillis();
		challengeAnnounced = false;

		// Reset progress for this challenge
		activeChallenge.currentCount = 0;
	}

	public static String getActiveChallenge() {
		if (activeChallenge == null || !challengeAnnounced) return null;
		return activeChallenge.title + " - " + activeChallenge.getProgressText();
	}
}