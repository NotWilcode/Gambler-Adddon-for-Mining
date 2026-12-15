package dev.skysurveyor.addon.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

public final class CasinoStyle {
	public static final int CABINET = 0xFF21120C;
	public static final int BODY = 0xFF382016;
	public static final int FELT = 0xFF0D3025;
	public static final int REEL = 0xFF07120F;
	public static final int GOLD = 0xFFFFC84A;
	public static final int PALE_GOLD = 0xFFFFE7A0;
	public static final int RED = 0xFF9D2430;
	public static final int[] BULBS = { GOLD, 0xFFFFF2C2, 0xFFE95243, 0xFF55D795 };

	private CasinoStyle() {
	}

	public static long millis() {
		return System.nanoTime() / 1_000_000L;
	}

	public static void fill(GuiGraphicsExtractor g, int x, int y, int w, int h, int color, float alpha) {
		if (w <= 0 || h <= 0) return;
		g.fill(x, y, x + w, y + h, ARGB.multiplyAlpha(color, alpha));
	}

	/** Big slot-machine panel: shadow, gold trim, wood body, felt interior. */
	public static void cabinet(GuiGraphicsExtractor g, int x, int y, int w, int h, float alpha) {
		fill(g, x - 5, y - 5, w + 10, h + 10, 0xA0000000, alpha);
		fill(g, x - 3, y - 3, w + 6, h + 6, GOLD, alpha);
		fill(g, x, y, w, h, CABINET, alpha);
		fill(g, x + 4, y + 4, w - 8, h - 8, BODY, alpha);
		fill(g, x + 8, y + 8, w - 16, h - 16, CABINET, alpha);
		fill(g, x + 9, y + 9, w - 18, h - 18, FELT, alpha);
		fill(g, x + 9, y + 9, w - 18, 2, PALE_GOLD, alpha);
		fill(g, x + 9, y + h - 11, w - 18, 2, GOLD, alpha);
	}

	/** Small gold-framed window, like one reel. */
	public static void reelFrame(GuiGraphicsExtractor g, int x, int y, int w, int h, float alpha) {
		fill(g, x, y, w, h, GOLD, alpha);
		fill(g, x + 2, y + 2, w - 4, h - 4, 0xFF49301B, alpha);
		fill(g, x + 4, y + 4, w - 8, h - 8, 0xFFB7883F, alpha);
	}

	public static void bulb(GuiGraphicsExtractor g, int cx, int cy, int color, float alpha) {
		fill(g, cx - 3, cy - 3, 6, 6, 0xFF2A130D, alpha);
		fill(g, cx - 2, cy - 2, 4, 4, color, alpha);
		fill(g, cx - 1, cy - 1, 2, 2, PALE_GOLD, alpha);
	}

	/** A row of chasing marquee bulbs. speed: ms per step (100 = fast, 180 = calm). */
	public static void bulbRow(GuiGraphicsExtractor g, int x, int y, int width, long time, int speed, float alpha) {
		int count = Math.max(4, width / 14);
		for (int i = 0; i < count; i++) {
			int bx = x + i * width / Math.max(1, count - 1);
			bulb(g, bx, y, BULBS[Math.floorMod(i - (int) (time / speed), BULBS.length)], alpha);
		}
	}
}