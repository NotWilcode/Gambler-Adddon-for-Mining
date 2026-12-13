package dev.skysurveyor.addon.ui;

import java.util.Locale;

// How exciting a proc is. Thresholds are guesses; tune them to your real proc sizes.
enum PristineTier {
	COMMON(0.0f, 8, 0.0f),
	UNCOMMON(0.25f, 16, 0.0f),
	RARE(0.55f, 30, 0.0f),
	LEGENDARY(1.0f, 64, 3.0f);

	static final int UNCOMMON_AMOUNT = 100;
	static final int RARE_AMOUNT = 500;
	static final int LEGENDARY_AMOUNT = 2_000;

	final float flash;
	final int particles;
	final float shake;

	PristineTier(float flash, int particles, float shake) {
		this.flash = flash;
		this.particles = particles;
		this.shake = shake;
	}

	boolean glow() {
		return this != COMMON;
	}

	boolean rainbow() {
		return this == LEGENDARY;
	}

	boolean fanfare() {
		return this == RARE || this == LEGENDARY;
	}

	PristineTier next() {
		PristineTier[] all = values();
		return all[Math.min(ordinal() + 1, all.length - 1)];
	}

	static PristineTier byAmount(int amount) {
		if (amount >= LEGENDARY_AMOUNT) return LEGENDARY;
		if (amount >= RARE_AMOUNT) return RARE;
		if (amount >= UNCOMMON_AMOUNT) return UNCOMMON;
		return COMMON;
	}

	static boolean upgradesGrade(String gemstone) {
		String name = gemstone.toLowerCase(Locale.ROOT);
		return name.contains("flawless") || name.contains("perfect");
	}

	static PristineTier of(String gemstone, int amount) {
		PristineTier base = byAmount(amount);
		return upgradesGrade(gemstone) ? base.next() : base;
	}
}
