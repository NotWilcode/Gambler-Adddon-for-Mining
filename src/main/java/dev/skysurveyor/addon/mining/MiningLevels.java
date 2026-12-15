package dev.skysurveyor.addon.mining;

public final class MiningLevels {
	public static final int MAX_LEVEL = 200;
	private static final long[] FIXED = { 0, 50, 125, 200, 300, 500, 750, 1_000, 1_500, 2_000, 3_500, 5_000, 7_500,
			10_000, 15_000, 20_000, 30_000, 50_000, 75_000, 100_000, 200_000 };
	private static final long[] TOTAL = new long[MAX_LEVEL + 1];

	static {
		for (int level = 1; level <= MAX_LEVEL; level++) TOTAL[level] = TOTAL[level - 1] + levelExp(level);
	}

	public record Progress(int level, long intoLevel, long needed, double fraction) {
		public boolean maxed() {
			return needed == 0;
		}
	}

	private MiningLevels() {
	}

	/** XP needed to go from (level - 1) to level. */
	public static long levelExp(int level) {
		if (level <= 0) return 0;
		if (level < FIXED.length) return FIXED[level];
		if (level <= 44) return 100_000L * (level - 18);
		if (level == 45) return 2_750_000L;
		if (level == 46) return 2_900_000L;
		return 3_100_000L + 300_000L * (level - 47);
	}

	/** Cumulative XP required to reach level. */
	public static long totalExp(int level) {
		return TOTAL[Math.max(0, Math.min(MAX_LEVEL, level))];
	}

	public static int levelFor(long totalXp) {
		int low = 0, high = MAX_LEVEL;
		while (low < high) {
			int mid = (low + high + 1) >>> 1;
			if (TOTAL[mid] <= totalXp) low = mid;
			else high = mid - 1;
		}
		return low;
	}

	public static Progress progress(long totalXp) {
		long xp = Math.max(0, totalXp);
		int level = levelFor(xp);
		if (level >= MAX_LEVEL) return new Progress(level, 0, 0, 1.0);
		long into = xp - TOTAL[level];
		long needed = levelExp(level + 1);
		return new Progress(level, into, needed, into / (double) needed);
	}

	public static int levelForRequirement(long needed) {
		for (int level = 1; level <= 60; level++) {
			long exp = levelExp(level);
			if (Math.abs(exp - needed) <= exp * 0.01) return level;
		}
		return -1;
	}
}