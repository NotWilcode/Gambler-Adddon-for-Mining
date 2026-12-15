package dev.skysurveyor.addon.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;

/**
 * The "juice" look shared by every screen and HUD piece the add-on draws: thick black outlines, rainbow trim,
 * glowing rainbow text, chunky buttons, sweeping shine, sparkles and particle bursts. Matches the combo, popup and
 * toast effects in {@link PristineEffects}.
 */
public final class DopamineStyle {
	public static final int GOLD = 0xFFFFC84A;
	public static final int PALE_GOLD = 0xFFFFE7A0;
	public static final int INK = 0xFF050A08;
	public static final int BODY = 0xFF10211B;
	public static final int BODY_LIGHT = 0xFF1B3A2E;
	public static final int GREEN = 0xFF3DDC6B;
	public static final int RED = 0xFFFF4D5A;
	public static final int BLUE = 0xFF438BFF;
	public static final int PURPLE = 0xFFB36BFF;
	public static final int PINK = 0xFFFF5F9E;
	public static final int ORANGE = 0xFFFFA52B;
	public static final int TEXT_DIM = 0xFF9AA79F;

	private DopamineStyle() {
	}

	public static long now() {
		return System.nanoTime() / 1_000_000L;
	}

	public static int rainbow(long now, float offset) {
		return PristineMotion.rainbow(now, offset);
	}

	public static int mix(int a, int b, float amount) {
		return PristineMotion.lerpColor(a, b, amount);
	}

	public static float clamp01(float value) {
		return PristineMotion.clamp01(value);
	}

	/** 0 -> 1.3 -> 1.0 overshoot; same curve the proc popups use. */
	public static float pop(long elapsed) {
		return PristineMotion.popScale(elapsed);
	}

	public static int alpha(int color, int alpha) {
		return ARGB.color(Math.max(0, Math.min(255, alpha)), color);
	}

	// ---- primitives ------------------------------------------------------------------------------------------

	public static void fill(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
		if (w <= 0 || h <= 0) return;
		g.fill(x, y, x + w, y + h, color);
	}

	public static void outline(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
		if (w <= 0 || h <= 0) return;
		g.outline(x, y, w, h, color);
	}

	/** Text with the same rainbow/glow options the combo and popups use, centered on centerX. */
	public static void text(GuiGraphicsExtractor g, Font font, String text, float centerX, float y, float scale,
			int color, boolean glow, boolean rainbow, long now) {
		textFaded(g, font, text, centerX, y, scale, color, 255, glow, rainbow, now);
	}

	public static void textFaded(GuiGraphicsExtractor g, Font font, String text, float centerX, float y, float scale,
			int color, int alpha, boolean glow, boolean rainbow, long now) {
		PristineText.draw(g, font, text, centerX, y, scale, ARGB.color(Math.max(0, Math.min(255, alpha)), color), alpha,
				new PristineText.Style(glow, rainbow, 0f), now);
	}

	public static void shadowText(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color) {
		g.text(font, text, x, y, color, true);
	}

	// ---- panels, bars, buttons -------------------------------------------------------------------------------

	/** Chunky dark panel: drop shadow, black outline, gold inner line, scrolling rainbow trim on top. */
	public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, long now) {
		fill(g, x + 2, y + 3, w, h, 0x66000000);
		fill(g, x - 2, y - 2, w + 4, h + 4, INK);
		fill(g, x, y, w, h, BODY);
		int segments = Math.max(1, w / 6);
		for (int i = 0; i < segments; i++) {
			int sx = x + i * w / segments;
			int ex = x + (i + 1) * w / segments;
			fill(g, sx, y, ex - sx, 3, rainbow(now, i * 0.045f));
		}
		fill(g, x, y + 3, w, 1, 0x38FFFFFF);
		outline(g, x, y, w, h, 0x90FFC84A);
	}

	/** Light diagonal band that sweeps across the area every couple of seconds. */
	public static void shine(GuiGraphicsExtractor g, int x, int y, int w, int h, long now, int alpha) {
		if (w <= 0 || h <= 0) return;
		long period = 2400;
		float t = (now % period) / (float) period;
		int pos = (int) (t * (w + h + 24)) - 12;
		int color = ARGB.color(Math.max(0, Math.min(255, alpha)), 0xFFFFFFFF);
		for (int row = 0; row < h; row++) {
			int x0 = Math.max(0, pos - row);
			int x1 = Math.min(w, pos - row + 6);
			if (x1 > x0) g.fill(x + x0, y + row, x + x1, y + row + 1, color);
		}
	}

	/** Progress bar with a flowing rainbow fill, moving stripes, highlight and a shine sweep. */
	public static void rainbowBar(GuiGraphicsExtractor g, int x, int y, int w, int h, float fraction, long now) {
		fill(g, x - 2, y - 2, w + 4, h + 4, INK);
		fill(g, x, y, w, h, 0xFF0A1511);
		float f = clamp01(fraction);
		int filled = Math.round(w * f);
		if (f > 0f && filled < 3) filled = Math.min(3, w);
		int chunk = 4;
		for (int cx = 0; cx < filled; cx += chunk) {
			int cw = Math.min(chunk, filled - cx);
			fill(g, x + cx, y, cw, h, rainbow(now, cx * 0.004f));
		}
		if (filled > 0) {
			int offset = (int) ((now / 35) % 14);
			for (int s = -14 + offset; s < filled; s += 14) {
				int x0 = Math.max(0, s);
				int x1 = Math.min(filled, s + 5);
				if (x1 > x0) fill(g, x + x0, y, x1 - x0, h, 0x28FFFFFF);
			}
			fill(g, x, y + h - Math.max(2, h / 3), filled, Math.max(2, h / 3), 0x38000000);
			fill(g, x, y + 1, filled, Math.max(1, h / 4), 0x70FFFFFF);
			shine(g, x, y, filled, h, now, 0x60);
		}
		for (int i = 1; i < 10; i++) fill(g, x + w * i / 10, y + h - 3, 1, 3, 0x66000000);
	}

	/** Chunky candy button. Hover lights it up with rainbow text; a press pushes the face down. */
	public static void button(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String label, int color,
			boolean hovered, boolean pressed, long now) {
		int lip = 3;
		int face = hovered ? mix(color, 0xFFFFFFFF, 0.18f) : color;
		int shade = mix(color, 0xFF000000, 0.5f);
		fill(g, x - 2, y - 2, w + 4, h + 4, INK);
		fill(g, x, y, w, h, shade);
		int faceY = pressed ? y + lip - 1 : y;
		int faceH = h - (pressed ? 1 : lip);
		fill(g, x, faceY, w, faceH, face);
		fill(g, x + 1, faceY + 1, w - 2, 1, 0x70FFFFFF);
		if (hovered) shine(g, x, faceY, w, faceH, now, 0x40);
		float textY = faceY + (faceH - font.lineHeight) / 2f + 1f;
		PristineText.draw(g, font, label, x + w / 2f, textY, 1f, 0xFFFFFFFF, 255,
				new PristineText.Style(false, hovered, 0f), now);
	}

	/** On/off switch. {@code position} is the knob position 0..1 (animate it for a slide). */
	public static void toggle(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, boolean on,
			float position, boolean hovered) {
		float p = clamp01(position);
		fill(g, x - 1, y - 1, w + 2, h + 2, INK);
		fill(g, x, y, w, h, mix(0xFF5A2F36, GREEN, p));
		int knob = h - 2;
		int kx = x + 1 + Math.round((w - knob - 2) * p);
		String label = on ? "ON" : "OFF";
		int textX = on ? x + 4 : x + w - 4 - font.width(label);
		g.text(font, label, textX, y + (h - font.lineHeight) / 2 + 1, 0xFFFFFFFF, true);
		fill(g, kx - 1, y, knob + 2, h, INK);
		fill(g, kx, y + 1, knob, knob, hovered ? 0xFFFFFFFF : 0xFFE6EEE8);
		fill(g, kx + 1, y + 2, knob - 2, 1, on ? PALE_GOLD : 0xFFFFFFFF);
	}

	/** Row background behind a label and its control. */
	public static void rowPlate(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hovered) {
		fill(g, x - 1, y - 1, w + 2, h + 2, INK);
		fill(g, x, y, w, h, hovered ? mix(BODY_LIGHT, 0xFFFFFFFF, 0.08f) : BODY_LIGHT);
		fill(g, x, y, w, 1, 0x30FFFFFF);
	}

	/** Twinkling plus-shaped stars scattered inside an area. */
	public static void sparkles(GuiGraphicsExtractor g, int x, int y, int w, int h, long now, int count, int seed) {
		for (int i = 0; i < count; i++) {
			int cycle = 900 + (i * 131) % 600;
			long phase = now + i * 377L + seed * 91L;
			long t = phase % cycle;
			if (t > 380) continue;
			long cycleNumber = phase / cycle;
			int hash = (int) ((i * 73856093L) ^ (cycleNumber * 19349663L) ^ (seed * 83492791L));
			hash = Math.abs(hash == Integer.MIN_VALUE ? 0 : hash);
			int px = x + hash % Math.max(1, w);
			int py = y + (hash / 977) % Math.max(1, h);
			float k = t / 380f;
			int arm = k < 0.5f ? 1 + (int) (k * 6f) : 1 + (int) ((1f - k) * 6f);
			int color = ARGB.color((int) (255 * (1f - k * 0.6f)), i % 2 == 0 ? PALE_GOLD : 0xFFFFFFFF);
			g.fill(px - arm, py, px + arm + 1, py + 1, color);
			g.fill(px, py - arm, px + 1, py + arm + 1, color);
		}
	}

	// ---- sound and particles ---------------------------------------------------------------------------------

	public static void pling(float pitch, float volume) {
		float clamped = Math.max(0.5f, Math.min(2.0f, pitch));
		Minecraft.getInstance().getSoundManager()
				.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING.value(), clamped, volume));
	}

	/** Particle burst at a point (respects the Particles effect toggle). */
	public static void burst(float x, float y, int count, int color, boolean rainbow) {
		PristineEffects.spawnParticles(x, y, x, y, count, color, rainbow, 1.0f, now());
	}

	/** Particle burst spread over a rectangle. */
	public static void burstArea(float x0, float y0, float x1, float y1, int count, int color, boolean rainbow) {
		PristineEffects.spawnParticles(x0, y0, x1, y1, count, color, rainbow, 1.3f, now());
	}

	/** Screen flash, shake and a big rainbow burst for level-ups. */
	public static void bigCelebration(float x0, float y0, float x1, float y1) {
		long now = now();
		PristineEffects.triggerFlash(1.0f, now);
		PristineEffects.triggerShake(3.0f, 500, now);
		PristineEffects.spawnParticles(x0, y0, x1, y1, 90, GOLD, true, 1.5f, now);
	}

	/** Draws and advances particles; screens call this because the HUD layer sits beneath them. */
	public static void drawParticles(GuiGraphicsExtractor g, long now) {
		PristineEffects.drawParticles(g, now);
	}
}
