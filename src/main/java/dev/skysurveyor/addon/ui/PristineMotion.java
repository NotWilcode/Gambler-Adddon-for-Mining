package dev.skysurveyor.addon.ui;

// Pure animation math, no Minecraft dependencies.
final class PristineMotion {
	static final int POP_PEAK_MILLIS = 130;
	static final int POP_MILLIS = 260;
	static final int SHAKE_MILLIS = 260;
	static final int COUNT_UP_MILLIS = 450;
	static final int FLASH_MILLIS = 500;

	private PristineMotion() {
	}

	static float clamp01(float value) {
		return Math.max(0f, Math.min(1f, value));
	}

	/** 0 -> 1.3 -> 1.0 overshoot. */
	static float popScale(long elapsed) {
		if (elapsed <= 0) return 0f;
		if (elapsed < POP_PEAK_MILLIS) {
			float t = elapsed / (float) POP_PEAK_MILLIS;
			return 1.3f * (1f - (1f - t) * (1f - t));
		}
		if (elapsed < POP_MILLIS) {
			float t = (elapsed - POP_PEAK_MILLIS) / (float) (POP_MILLIS - POP_PEAK_MILLIS);
			float smooth = t * t * (3f - 2f * t);
			return 1.3f - 0.3f * smooth;
		}
		return 1f;
	}

	/** Decaying wobble in pixels. Use different seeds for x and y. */
	static float shake(long elapsed, float amplitude, int seed) {
		if (elapsed < 0 || elapsed >= SHAKE_MILLIS) return 0f;
		float decay = 1f - elapsed / (float) SHAKE_MILLIS;
		return (float) Math.sin(elapsed * 0.11 + seed * 1.7) * amplitude * decay;
	}

	/** Number shown while the amount counts up from ~0 to its final value. */
	static int countUp(int amount, long elapsed) {
		if (amount <= 1 || elapsed >= COUNT_UP_MILLIS) return amount;
		if (elapsed <= 0) return 1;
		float t = elapsed / (float) COUNT_UP_MILLIS;
		float eased = 1f - (1f - t) * (1f - t) * (1f - t);
		return Math.max(1, Math.min(amount, (int) (amount * eased)));
	}

	/** Screen flash intensity 0..strength: fast attack, quadratic decay. */
	static float flash(long elapsed, float strength) {
		if (elapsed < 0 || elapsed >= FLASH_MILLIS) return 0f;
		if (elapsed < 50) return strength * elapsed / 50f;
		float t = (elapsed - 50) / (float) (FLASH_MILLIS - 50);
		return strength * (1f - t) * (1f - t);
	}

	static int hsv(float hue, float saturation, float value) {
		float h = hue - (float) Math.floor(hue);
		float scaled = h * 6f;
		int sector = (int) scaled;
		float f = scaled - sector;
		float p = value * (1f - saturation);
		float q = value * (1f - f * saturation);
		float t = value * (1f - (1f - f) * saturation);
		float r;
		float g;
		float b;
		switch (sector % 6) {
			case 0 -> { r = value; g = t; b = p; }
			case 1 -> { r = q; g = value; b = p; }
			case 2 -> { r = p; g = value; b = t; }
			case 3 -> { r = p; g = q; b = value; }
			case 4 -> { r = t; g = p; b = value; }
			default -> { r = value; g = p; b = q; }
		}
		return 0xFF000000 | channel(r) << 16 | channel(g) << 8 | channel(b);
	}

	private static int channel(float value) {
		return Math.max(0, Math.min(255, Math.round(value * 255f)));
	}

	static int rainbow(long millis, float offset) {
		return hsv((Math.floorMod(millis, 1_800L) / 1_800f) + offset, 0.75f, 1f);
	}

	static int lerpColor(int a, int b, float amount) {
		float t = clamp01(amount);
		int r = Math.round(((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
		int g = Math.round(((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
		int bl = Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
		return 0xFF000000 | r << 16 | g << 8 | bl;
	}
}
