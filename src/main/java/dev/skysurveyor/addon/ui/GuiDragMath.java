package dev.skysurveyor.addon.ui;

/** Pure helpers for the drag-and-drop editor (no Minecraft dependencies). */
final class GuiDragMath {
	static final int SNAP_DISTANCE = 5;

	private GuiDragMath() {
	}

	static final float MIN_SCALE = 0.5f;
	static final float MAX_SCALE = 2.0f;
	static final float SCALE_STEP = 0.1f;

	/** Keeps a scale in range and on a clean 10% step. */
	static float scale(float value) {
		if (!Float.isFinite(value)) return 1f;
		return Math.max(MIN_SCALE, Math.min(MAX_SCALE, Math.round(value * 10f) / 10f));
	}

	/** New start coordinate of a box scaled about an anchor (0 = start edge, 0.5 = middle, 1 = end edge). */
	static int scaledStart(int start, int size, float anchor, float scale) {
		return Math.round(start + size * anchor * (1f - scale));
	}

	static int clamp(int value, int min, int max) {
		if (max < min) return min;
		return Math.max(min, Math.min(max, value));
	}

	/**
	 * Snaps a box's start coordinate to the screen's start edge, end edge, or center.
	 *
	 * @return {snapped start, guide line coordinate or -1 when nothing snapped}
	 */
	static int[] snap(int start, int size, int screen, int distance) {
		int[] targets = { 0, (screen - size) / 2, screen - size };
		int[] guides = { 0, screen / 2, screen };
		int best = -1;
		int bestDelta = distance + 1;
		for (int i = 0; i < targets.length; i++) {
			int delta = Math.abs(start - targets[i]);
			if (delta < bestDelta) {
				bestDelta = delta;
				best = i;
			}
		}
		if (best < 0) return new int[] { start, -1 };
		return new int[] { targets[best], guides[best] };
	}
}
