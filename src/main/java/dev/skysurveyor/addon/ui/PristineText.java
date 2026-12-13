package dev.skysurveyor.addon.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

// Scaled, centered text with optional gold glow and per-letter rainbow.
// Vanilla's font renderer treats alpha 0-3 as fully opaque, so callers skip text below alpha 8.
final class PristineText {
	record Style(boolean glow, boolean rainbow, float hueOffset) {
		static final Style PLAIN = new Style(false, false, 0f);
	}

	private PristineText() {
	}

	static void draw(GuiGraphicsExtractor graphics, Font font, String text, float centerX, float y, float scale,
			int color, int alpha, Style style, long now) {
		if (alpha < 8 || scale <= 0.01f) return;
		graphics.pose().pushMatrix();
		try {
			graphics.pose().translate(centerX, y);
			graphics.pose().scale(scale, scale);
			int left = -font.width(text) / 2;
			if (style.glow()) {
				int glowAlpha = alpha / 3;
				if (glowAlpha >= 8) {
					int glow = ARGB.color(glowAlpha, 0xFFFFC84A);
					graphics.text(font, text, left - 1, 0, glow, false);
					graphics.text(font, text, left + 1, 0, glow, false);
					graphics.text(font, text, left, -1, glow, false);
					graphics.text(font, text, left, 1, glow, false);
				}
			}
			if (style.rainbow()) {
				int cursor = left;
				for (int i = 0; i < text.length(); i++) {
					String letter = text.substring(i, i + 1);
					int letterColor = ARGB.color(alpha, PristineMotion.rainbow(now, style.hueOffset() + i * 0.09f));
					graphics.text(font, letter, cursor, 0, letterColor, true);
					cursor += font.width(letter);
				}
			} else {
				graphics.text(font, text, left, 0, color, true);
			}
		} finally {
			graphics.pose().popMatrix();
		}
	}
}
