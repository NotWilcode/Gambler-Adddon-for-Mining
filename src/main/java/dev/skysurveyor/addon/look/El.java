package dev.skysurveyor.addon.look;

/**
 * One decorated box. x, y, w, h are where it sits on screen (gui px); boxWidth and boxHeight are its size in its own
 * pixels (before the box's scale). Gambler's own copy of what Surveyor used to hand to add-on looks.
 */
public final class El {
	public enum Kind {
		HUD, BOARD
	}

	private final String id;
	private final Kind kind;
	private final int x;
	private final int y;
	private final int w;
	private final int h;
	private final int bw;
	private final int bh;
	private final boolean ground;
	private final int header;

	/**
	 * @param ground true when there is room under the box for decoration along the bottom
	 * @param header board only: y of the line under the title, 0 = none
	 */
	public El(String id, Kind kind, int x, int y, int w, int h, int bw, int bh, boolean ground, int header) {
		this.id = id;
		this.kind = kind;
		this.x = x;
		this.y = y;
		this.w = w;
		this.h = h;
		this.bw = bw;
		this.bh = bh;
		this.ground = ground;
		this.header = header;
	}

	public String id() {
		return id;
	}

	public Kind kind() {
		return kind;
	}

	public int x() {
		return x;
	}

	public int y() {
		return y;
	}

	public int w() {
		return w;
	}

	public int h() {
		return h;
	}

	public int boxWidth() {
		return bw;
	}

	public int boxHeight() {
		return bh;
	}

	public boolean ground() {
		return ground;
	}

	public int header() {
		return header;
	}
}
