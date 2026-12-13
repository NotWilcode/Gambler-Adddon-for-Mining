package dev.skysurveyor.addon.ui;

// Streak of procs where each one lands within WINDOW_MILLIS of the previous.
final class PristineCombo {
	static final long WINDOW_MILLIS = 10_000;
	private static final int GOLD = 0xFFFFC84A;
	private static final int RED = 0xFFFF2A2A;

	private int count;
	private long lastHit;

	/** Registers a proc and returns the new streak length. */
	int hit(long now) {
		if (count > 0 && now - lastHit >= WINDOW_MILLIS) count = 0;
		count++;
		lastHit = now;
		return count;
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
