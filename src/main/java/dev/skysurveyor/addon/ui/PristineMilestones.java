package dev.skysurveyor.addon.ui;

import java.util.Locale;

// Pure milestone rules: 1M coins, then every 100M; every 100 pristines.
final class PristineMilestones {
	static final long PRISTINE_STEP = 100;
	static final double MILLION = 1_000_000d;
	static final double HUNDRED_MILLION = 100_000_000d;
	static final double BILLION = 1_000_000_000d;

	record Milestone(String title, String subtitle) {
	}

	private PristineMilestones() {
	}

	static Milestone pristine(long previous, long current) {
		long reached = current / PRISTINE_STEP * PRISTINE_STEP;
		if (current / PRISTINE_STEP <= previous / PRISTINE_STEP) return null;
		return new Milestone(reached + " PRISTINES", "Lifetime pristine finds");
	}

	/** Highest coin milestone at or below the value, or 0 if none reached. */
	static double coinMilestone(double value) {
		if (!Double.isFinite(value) || value < MILLION) return 0;
		if (value < HUNDRED_MILLION) return MILLION;
		return Math.floor(value / HUNDRED_MILLION) * HUNDRED_MILLION;
	}

	static Milestone forCoins(double reached) {
		String title;
		if (reached == MILLION) title = "MILLIONAIRE";
		else if (reached == BILLION) title = "BILLIONAIRE";
		else title = compact(reached) + " COINS";
		return new Milestone(title, "Session profit passed " + compact(reached) + " coins");
	}

	static Milestone coins(double previous, double current) {
		double before = coinMilestone(previous);
		double after = coinMilestone(current);
		return after > before ? forCoins(after) : null;
	}

	static String compact(double value) {
		if (value >= BILLION) return trim(value / BILLION) + "B";
		if (value >= MILLION) return trim(value / MILLION) + "M";
		if (value >= 1_000d) return trim(value / 1_000d) + "k";
		return Long.toString((long) value);
	}

	private static String trim(double value) {
		String text = String.format(Locale.ROOT, "%.1f", value);
		return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
	}
}
