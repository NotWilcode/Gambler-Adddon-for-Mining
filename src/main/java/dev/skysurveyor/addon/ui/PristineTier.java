package dev.skysurveyor.addon.ui;

import java.util.Locale;

// How exciting a proc is. 100 pristines in one proc is GREAT, 150 is a JACKPOT.
enum PristineTier {
	COMMON(0.0f, 8, 0.0f),
	UNCOMMON(0.25f, 16, 0.0f),
	GREAT(0.55f, 30, 0.0f),
	JACKPOT(1.0f, 64, 3.0f);

	static final int UNCOMMON_AMOUNT = 50;
	static final int GREAT_AMOUNT = 100;
	static final int JACKPOT_AMOUNT = 150;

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
		return this == JACKPOT;
	}

	boolean fanfare() {
		return this == GREAT || this == JACKPOT;
	}

	PristineTier next() {
		PristineTier[] all = values();
		return all[Math.min(ordinal() + 1, all.length - 1)];
	}

	static PristineTier byAmount(int amount) {
		if (amount >= JACKPOT_AMOUNT) return JACKPOT;
		if (amount >= GREAT_AMOUNT) return GREAT;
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
