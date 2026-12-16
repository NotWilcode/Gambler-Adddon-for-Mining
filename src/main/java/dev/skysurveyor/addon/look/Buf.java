package dev.skysurveyor.addon.look;

/**
 * An RGBA float canvas a look paints one HUD box onto. ox/oy is where the box's 0,0 sits inside the canvas, so a look can
 * draw margin around the box. Gambler's own copy: Surveyor 0.30 no longer exposes its canvas to add-ons.
 */
public final class Buf {
	private final int w;
	private final int h;
	private final int ox;
	private final int oy;
	private final float[] d;

	public Buf(int w, int h, int ox, int oy) {
		this.w = w;
		this.h = h;
		this.ox = ox;
		this.oy = oy;
		this.d = new float[w * h * 4];
	}

	public int width() {
		return w;
	}

	public int height() {
		return h;
	}

	/** Left margin past the box. */
	public int left() {
		return ox;
	}

	/** Top margin past the box. */
	public int top() {
		return oy;
	}

	/** Blends a colour over what is already there. Box coordinates. */
	public void putColor(int x, int y, double[] c, double a) {
		x += ox;
		y += oy;
		if (x < 0 || y < 0 || x >= w || y >= h || a <= 0) return;
		a = Math.min(1, a);
		int i = (y * w + x) * 4;
		double da = d[i + 3];
		double oa = a + da * (1 - a);
		d[i] = (float) ((c[0] * a + d[i] * da * (1 - a)) / oa);
		d[i + 1] = (float) ((c[1] * a + d[i + 1] * da * (1 - a)) / oa);
		d[i + 2] = (float) ((c[2] * a + d[i + 2] * da * (1 - a)) / oa);
		d[i + 3] = (float) oa;
	}

	/** Replaces whatever is there. Box coordinates. */
	public void setColor(int x, int y, double[] c, double a) {
		x += ox;
		y += oy;
		if (x < 0 || y < 0 || x >= w || y >= h) return;
		int i = (y * w + x) * 4;
		d[i] = (float) c[0];
		d[i + 1] = (float) c[1];
		d[i + 2] = (float) c[2];
		d[i + 3] = (float) a;
	}

	/** Packed ARGB. Canvas coordinates, not box coordinates. */
	public int argb(int x, int y) {
		int i = (y * w + x) * 4;
		int a = Math.round(Math.clamp(d[i + 3], 0f, 1f) * 255);
		if (a == 0) return 0;
		return a << 24 | channel(d[i]) << 16 | channel(d[i + 1]) << 8 | channel(d[i + 2]);
	}

	private static int channel(float v) {
		return Math.clamp(Math.round(v), 0, 255);
	}
}
