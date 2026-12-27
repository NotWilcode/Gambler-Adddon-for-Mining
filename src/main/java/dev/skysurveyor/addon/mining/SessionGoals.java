package dev.skysurveyor.addon.mining;

/** Goals that always progress, whatever gem you mine, and grow as you finish them. */
public final class SessionGoals {
	private static final int[] PROCS = { 10, 25, 50, 80, 120 };
	private static final int[] GEMS = { 500, 1_500, 3_000, 5_000, 8_000 };

	private int completed;
	private long progress;

	/** Counts one pristine proc. Returns true if it finished the current goal. */
	public boolean record(int gems) {
		progress += countsGems() ? gems : 1;
		if (progress < target()) return false;
		completed++;
		progress = 0;
		return true;
	}

	public int completed() {
		return completed;
	}

	private boolean countsGems() {
		return completed % 2 == 1;
	}

	private int target() {
		int[] targets = countsGems() ? GEMS : PROCS;
		return targets[Math.min(completed / 2, targets.length - 1)];
	}

	public String label() {
		return String.format(java.util.Locale.ROOT, "Goal: %,d / %,d %s", progress, target(),
				countsGems() ? "gems" : "pristines");
	}
}
