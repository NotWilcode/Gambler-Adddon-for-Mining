package dev.skysurveyor.addon.look;

import dev.skysurveyor.looks.Buf;
import dev.skysurveyor.looks.El;

// "Dopamine Rush": thick black outlines, a scrolling rainbow ring, chasing marquee lights, sweeping shine, bobbing
// star/gem/coin/bolt charms and twinkling sparkles for every decorated Surveyor surface.
public final class RainbowPaint {
	public record Opts(int accent, double opacity, long t) {
	}

	private static final int HEADER_HEIGHT = 18;
	private static final int[] MARGIN = { 0, 6, 3, 3 };
	private static final int[] BAYER = { 0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5 };
	private static final double[] INK = rgb(5, 10, 8);
	private static final double[] WHITE = rgb(255, 255, 255);
	private static final double[] GOLD = rgb(255, 200, 74);
	private static final double[] PALE_GOLD = rgb(255, 231, 160);
	private static final double[] BODY_TOP = rgb(26, 52, 43);
	private static final double[] BODY_BOTTOM = rgb(10, 24, 20);
	private static final String[] STAR = { "...x...", "..xxx..", "xxxxxxx", ".xxxxx.", "..xxx..", ".xx.xx.", ".x...x." };
	private static final String[] GEM = { ".xxxxx.", "xxxxxxx", ".xxxxx.", "..xxx..", "...x..." };
	private static final String[] BOLT = { "...xx", "..xx.", ".xxx.", "xxxxx", "..xx.", ".xx..", "xx..." };

	private RainbowPaint() {
	}

	private static double[] rgb(int red, int green, int blue) {
		return new double[] { red, green, blue };
	}

	private static double[] rgb(int color) {
		return rgb(color >> 16 & 255, color >> 8 & 255, color & 255);
	}

	private static double[] mix(double[] a, double[] b, double amount) {
		return new double[] { a[0] + (b[0] - a[0]) * amount, a[1] + (b[1] - a[1]) * amount,
				a[2] + (b[2] - a[2]) * amount };
	}

	static double[] hsv(double hue, double saturation, double value) {
		double h = (hue - Math.floor(hue)) * 6;
		int sector = (int) h;
		double f = h - sector;
		double p = value * (1 - saturation);
		double q = value * (1 - f * saturation);
		double t = value * (1 - (1 - f) * saturation);
		double r;
		double g;
		double b;
		switch (sector % 6) {
			case 0 -> { r = value; g = t; b = p; }
			case 1 -> { r = q; g = value; b = p; }
			case 2 -> { r = p; g = value; b = t; }
			case 3 -> { r = p; g = q; b = value; }
			case 4 -> { r = t; g = p; b = value; }
			default -> { r = value; g = p; b = q; }
		}
		return rgb((int) Math.round(r * 255), (int) Math.round(g * 255), (int) Math.round(b * 255));
	}

	private static double q(double value, int levels, int x, int y) {
		double bayer = (BAYER[Math.floorMod(y, 4) * 4 + Math.floorMod(x, 4)] + 0.5) / 16;
		return Math.max(0, Math.floor(value * levels + bayer * 0.999)) / levels;
	}

	private static double breath(double time, double phase, double length) {
		return 0.5 + 0.5 * Math.sin(time / length * Math.PI * 2 + phase * 6.283);
	}

	public static int[] room(boolean ground) {
		return new int[] { 1, HEADER_HEIGHT, 1, ground ? 10 : 1 };
	}

	public static Buf paint(El e, Opts o) {
		Buf b = new Buf(e.boxWidth() + MARGIN[2] + MARGIN[3], e.boxHeight() + MARGIN[0] + MARGIN[1], MARGIN[2],
				MARGIN[0]);
		body(b, e, o.opacity(), o.t());
		header(b, e, o.t());
		charms(b, e, o.accent(), o.t());
		sparkles(b, e, o.t());
		outline(b, e, o.t());
		return b;
	}

	private static boolean inside(int x, int y, int w, int h) {
		if (x < 0 || y < 0 || x >= w || y >= h) return false;
		int corner = y == 0 || y == h - 1 ? 1 : 0;
		return x >= corner && x < w - corner;
	}

	private static boolean onRim(int x, int y, int w, int h) {
		return inside(x, y, w, h) && (!inside(x - 1, y, w, h) || !inside(x + 1, y, w, h) || !inside(x, y - 1, w, h)
				|| !inside(x, y + 1, w, h));
	}

	private static void body(Buf b, El e, double opacity, long t) {
		int w = e.boxWidth();
		int h = e.boxHeight();
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				if (!inside(x, y, w, h)) continue;
				double shade = q(y / (double) Math.max(1, h - 1), 5, e.x() + x, e.y() + y);
				double[] color = mix(BODY_TOP, BODY_BOTTOM, shade);
				color = mix(color, hsv(x / 90.0 - t / 4000.0, 0.7, 0.55), 0.07);
				b.setColor(x, y, color, opacity);
			}
		}
	}

	private static void header(Buf b, El e, long t) {
		int w = e.boxWidth();
		if (w < 8) return;
		// brighter header band
		for (int y = 3; y < HEADER_HEIGHT - 1; y++) {
			for (int x = 2; x < w - 2; x++) b.putColor(x, y, rgb(62, 120, 96), 0.22);
		}
		// scrolling rainbow strip
		for (int x = 2; x < w - 2; x++) {
			double[] c = hsv(x / 70.0 - t / 1500.0, 0.8, 1.0);
			b.setColor(x, 2, c, 1);
			b.setColor(x, 3, mix(c, WHITE, 0.35), 1);
		}
		// diagonal shine sweep across the header
		double center = -12 + Math.floorMod(t, 3200) / 3200.0 * (w + 24);
		for (int y = 4; y < HEADER_HEIGHT - 2; y++) {
			for (int dx = -3; dx <= 3; dx++) {
				double alpha = 0.24 * (1 - Math.abs(dx) / 4.0);
				b.putColor((int) Math.round(center) + dx - (y - 4) / 2, y, WHITE, alpha);
			}
		}
		// chasing marquee lights
		long step = t / 160;
		for (int x = 5; x < w - 6; x += 6) {
			long index = (x - 5) / 6;
			boolean lit = Math.floorMod(index + step, 3) != 0;
			double[] c = lit ? hsv(index * 0.13 - t / 700.0, 0.85, 1.0) : rgb(40, 70, 58);
			b.setColor(x, HEADER_HEIGHT - 4, c, 1);
			b.setColor(x + 1, HEADER_HEIGHT - 4, c, 1);
			if (lit) {
				b.putColor(x, HEADER_HEIGHT - 5, c, 0.35);
				b.putColor(x + 1, HEADER_HEIGHT - 5, c, 0.35);
			}
		}
		for (int x = 2; x < w - 2; x++) {
			b.setColor(x, HEADER_HEIGHT - 1, hsv(x / 60.0 + t / 1800.0, 0.75, 0.95), 1);
		}
		if (e.kind() == El.Kind.BOARD && e.header() > 0) {
			for (int x = 2; x < w - 2; x++) b.putColor(x, e.header(), hsv(x / 60.0 - t / 1800.0, 0.6, 1.0), 0.75);
		}
	}

	private static void sprite(Buf b, int cx, int cy, String[] rows, long t, double hueOffset, double[] flat) {
		int top = cy - rows.length / 2;
		int left = cx - rows[0].length() / 2;
		for (int pass = 0; pass < 2; pass++) {
			for (int y = 0; y < rows.length; y++) {
				for (int x = 0; x < rows[y].length(); x++) {
					if (rows[y].charAt(x) != 'x') continue;
					if (pass == 0) {
						for (int dy = -1; dy <= 1; dy++) {
							for (int dx = -1; dx <= 1; dx++) b.setColor(left + x + dx, top + y + dy, INK, 1);
						}
					} else {
						double[] c = flat != null ? flat : hsv(hueOffset + y * 0.09 - t / 900.0, 0.8, 1.0);
						b.setColor(left + x, top + y, y == 0 ? mix(c, WHITE, 0.4) : c, 1);
					}
				}
			}
		}
	}

	private static void coin(Buf b, int cx, int cy, long t) {
		for (int y = -3; y <= 3; y++) {
			for (int x = -3; x <= 3; x++) {
				double d = Math.hypot(x, y);
				if (d > 3.4) continue;
				double[] c = d > 2.4 ? INK : mix(GOLD, PALE_GOLD, (y < 0 ? 0.6 : 0.1) + 0.3 * breath(t, 0.2, 1400));
				b.setColor(cx + x, cy + y, c, 1);
			}
		}
		b.setColor(cx, cy - 1, INK, 1);
		b.setColor(cx, cy, INK, 1);
		b.setColor(cx, cy + 1, INK, 1);
	}

	private static void charms(Buf b, El e, int accent, long t) {
		if (e.boxHeight() <= HEADER_HEIGHT + 2) return;
		int w = e.boxWidth();
		int count = w >= 78 ? 4 : w >= 60 ? 3 : w >= 38 ? 2 : w >= 12 ? 1 : 0;
		int first = Math.floorMod(Math.floorDiv(e.x(), 32), 4);
		for (int i = 0; i < count; i++) {
			int x = count == 4 ? 9 + i * (w - 18) / 3 : (i + 1) * w / (count + 1);
			int bob = (int) Math.round(Math.sin(t / 260.0 + i * 1.7 + e.x() * 0.05));
			int y = 9 + bob;
			switch (count == 4 ? i : Math.floorMod(first + i, 4)) {
				case 0 -> sprite(b, x, y, STAR, t, i * 0.21, null);
				case 1 -> sprite(b, x, y, GEM, t, i * 0.21 + 0.4, null);
				case 2 -> coin(b, x, y, t);
				default -> sprite(b, x, y, BOLT, t, 0, mix(rgb(accent), PALE_GOLD, 0.35 + 0.5 * breath(t, i * 0.3, 1100)));
			}
		}
	}

	private static void sparkles(Buf b, El e, long t) {
		int w = e.boxWidth();
		int h = e.boxHeight();
		if (w < 20 || h < HEADER_HEIGHT + 8) return;
		int count = 2 + w / 50;
		for (int i = 0; i < count; i++) {
			int cycle = 1000 + (i * 173) % 700;
			long phase = t + i * 419L + e.x() * 7L;
			long within = Math.floorMod(phase, cycle);
			if (within > 420) continue;
			long number = Math.floorDiv(phase, cycle);
			int hash = (int) ((i * 73856093L) ^ (number * 19349663L) ^ (e.y() * 83492791L));
			hash = Math.abs(hash == Integer.MIN_VALUE ? 0 : hash);
			int px = 4 + hash % Math.max(1, w - 8);
			int py = HEADER_HEIGHT + 3 + (hash / 977) % Math.max(1, h - HEADER_HEIGHT - 6);
			double k = within / 420.0;
			int arm = 1 + (int) (2 * (1 - Math.abs(2 * k - 1)));
			double[] c = i % 2 == 0 ? PALE_GOLD : WHITE;
			for (int d = -arm; d <= arm; d++) {
				b.putColor(px + d, py, c, 0.9 - 0.4 * Math.abs(d) / (arm + 1.0));
				b.putColor(px, py + d, c, 0.9 - 0.4 * Math.abs(d) / (arm + 1.0));
			}
		}
	}

	private static void outline(Buf b, El e, long t) {
		int w = e.boxWidth();
		int h = e.boxHeight();
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				if (onRim(x, y, w, h)) {
					b.setColor(x, y, INK, 1);
				} else if (inside(x, y, w, h) && (onRim(x - 1, y, w, h) || onRim(x + 1, y, w, h)
						|| onRim(x, y - 1, w, h) || onRim(x, y + 1, w, h))) {
					b.setColor(x, y, hsv((x + y * 1.4) / (w + h + 1.0) * 1.6 - t / 2200.0, 0.85, 1.0), 1);
				}
			}
		}
		// thick outer outline plus a soft drop shadow in the margin
		for (int y = 1; y < h - 1; y++) {
			b.setColor(-1, y, INK, 1);
			b.setColor(-2, y, INK, 1);
			b.setColor(w, y, INK, 1);
			b.setColor(w + 1, y, INK, 1);
		}
		for (int x = 1; x < w - 1; x++) {
			b.setColor(x, h, INK, 1);
			b.setColor(x, h + 1, INK, 1);
			b.putColor(x + 1, h + 2, INK, 0.35);
			b.putColor(x + 1, h + 3, INK, 0.2);
		}
	}
}
