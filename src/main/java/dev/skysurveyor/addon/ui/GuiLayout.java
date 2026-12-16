package dev.skysurveyor.addon.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import dev.skysurveyor.addon.SurveyorBridge;
import dev.skysurveyor.addon.ui.PristinePopupSettings.GuiPosition;

/**
 * Where every movable overlay sits at offset (0, 0), and its size. The real draw code and the drag-and-drop
 * editor both read from here, so what you see in the editor is exactly where the overlay shows up in game.
 */
public final class GuiLayout {
	public record Rect(int x, int y, int w, int h) {
		public boolean contains(double px, double py) {
			return px >= x && px < x + w && py >= y && py < y + h;
		}

		Rect shifted(int dx, int dy) {
			return new Rect(x + dx, y + dy, w, h);
		}
	}

	public static final int MINING_XP_W = 210;
	public static final int MINING_XP_H = 44;
	public static final int MINING_XP_TOP = 18;
	static final int COMBO_LEFT = 12;
	static final int TOAST_MARGIN = 6;
	static final int SAMPLE_COMBO = 3;
	static final String[] TOAST_GEMS = { "Perfect Ruby Gemstone", "Flawless Jade Gemstone", "Flawed Topaz Gemstone" };
	static final long[] TOAST_AMOUNTS = { 2_500, 310, 42 };

	private GuiLayout() {
	}

	static float comboTop(int guiHeight) {
		return guiHeight * 0.33f;
	}

	static int toastBaseY(int guiHeight) {
		return guiHeight * 3 / 10;
	}

	static int bannerTop(int guiHeight) {
		return guiHeight * 18 / 100;
	}

	static float comboScale() {
		return 2f * PristineCombo.scale(SAMPLE_COMBO);
	}

	static String toastText(int index) {
		return "+" + PristineEffects.format(TOAST_AMOUNTS[index]) + " " + TOAST_GEMS[index];
	}

	/** Default (zero-offset) bounds at the player's chosen size. */
	public static Rect base(GuiPosition position, Font font, int sw, int sh) {
		Rect r = natural(position, font, sw, sh);
		float s = PristinePopupSettings.guiScale(position);
		return new Rect(GuiDragMath.scaledStart(r.x(), r.w(), anchorX(position), s),
				GuiDragMath.scaledStart(r.y(), r.h(), anchorY(position), s), Math.round(r.w() * s),
				Math.round(r.h() * s));
	}

	/** Which point of an overlay stays put when it is resized, as a fraction of its width. */
	private static float anchorX(GuiPosition position) {
		return switch (position) {
			case COMBO -> 0f;
			case TOASTS -> 1f;
			case SHAFT_ENTRY -> SurveyorBridge.installed() ? 0.5f : 0f;
			case MINING_XP, BANNER -> 0.5f;
		};
	}

	private static float anchorY(GuiPosition position) {
		return switch (position) {
			case SHAFT_ENTRY -> SurveyorBridge.installed() ? 0.5f : 1f;
			case MINING_XP, COMBO, TOASTS, BANNER -> 0f;
		};
	}

	/** Maps a full-size x coordinate of an overlay to where it lands on screen after resizing. */
	public static float screenX(GuiPosition position, Font font, int sw, int sh, float x) {
		Rect r = unscaled(position, font, sw, sh);
		float pivot = r.x() + r.w() * anchorX(position);
		return pivot + (x - pivot) * PristinePopupSettings.guiScale(position);
	}

	public static float screenY(GuiPosition position, Font font, int sw, int sh, float y) {
		Rect r = unscaled(position, font, sw, sh);
		float pivot = r.y() + r.h() * anchorY(position);
		return pivot + (y - pivot) * PristinePopupSettings.guiScale(position);
	}

	/** Resizes everything drawn at full-size coordinates until {@link #pop}. */
	public static void push(GuiGraphicsExtractor g, GuiPosition position, Font font, int sw, int sh) {
		Rect r = unscaled(position, font, sw, sh);
		float x = r.x() + r.w() * anchorX(position);
		float y = r.y() + r.h() * anchorY(position);
		float s = PristinePopupSettings.guiScale(position);
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(s, s);
		g.pose().translate(-x, -y);
	}

	public static void pop(GuiGraphicsExtractor g) {
		g.pose().popMatrix();
	}

	/** Bounds with the saved offset but before resizing: the coordinates to draw at between push and pop. */
	public static Rect unscaled(GuiPosition position, Font font, int sw, int sh) {
		return natural(position, font, sw, sh).shifted(PristinePopupSettings.guiOffsetX(position),
				PristinePopupSettings.guiOffsetY(position));
	}

	/** Full-size, zero-offset bounds. Dynamic overlays use a representative sample for their size. */
	private static Rect natural(GuiPosition position, Font font, int sw, int sh) {
		return switch (position) {
			case MINING_XP -> new Rect((sw - MINING_XP_W) / 2, MINING_XP_TOP, MINING_XP_W, MINING_XP_H);
			case SHAFT_ENTRY -> {
				if (SurveyorBridge.installed()) {
					// matches ShaftEntryOverlay: centered cabinet
					int w = Math.min(320, Math.max(180, sw - 48));
					int h = 390;
					yield new Rect((sw - w) / 2, (sh - h) / 2, w, h);
				}
				yield new Rect(12, sh - StandaloneShaftWheel.PANEL_HEIGHT - 12, StandaloneShaftWheel.PANEL_WIDTH,
						StandaloneShaftWheel.PANEL_HEIGHT);
			}
			case COMBO -> {
				float scale = comboScale();
				String text = "x" + SAMPLE_COMBO + " COMBO!";
				int w = (int) Math.ceil(font.width(text) * scale);
				int h = (int) Math.ceil(font.lineHeight * scale) + 7;
				yield new Rect(COMBO_LEFT, (int) comboTop(sh), w, h);
			}
			case TOASTS -> {
				int boxH = font.lineHeight + 8;
				int w = 0;
				for (int i = 0; i < TOAST_GEMS.length; i++) w = Math.max(w, font.width(toastText(i)) + 14);
				int h = TOAST_GEMS.length * (boxH + 3) - 3;
				yield new Rect(sw - w - TOAST_MARGIN, toastBaseY(sh), w, h);
			}
			case BANNER -> {
				int titleH = (int) Math.ceil(font.lineHeight * 3.0f);
				int subH = (int) Math.ceil(font.lineHeight * 1.5f);
				int w = Math.max((int) Math.ceil(font.width("NEW RECORD!") * 3.0f),
						(int) Math.ceil(font.width("Best combo: x12") * 1.5f));
				yield new Rect((sw - w) / 2, bannerTop(sh), w, titleH + 6 + subH);
			}
		};
	}

	/** Bounds including the player's saved offset: where the overlay really is. */
	public static Rect current(GuiPosition position, Font font, int sw, int sh) {
		return base(position, font, sw, sh).shifted(PristinePopupSettings.guiOffsetX(position),
				PristinePopupSettings.guiOffsetY(position));
	}
}
