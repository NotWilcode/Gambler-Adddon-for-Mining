package dev.skysurveyor.addon.mining;

import java.util.Locale;
import java.util.Random;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import dev.skysurveyor.addon.ui.CasinoStyle;
import dev.skysurveyor.addon.ui.PristinePopupSettings;
import dev.skysurveyor.addon.ui.PristinePopupSettings.GuiPosition;

public final class MiningXpBar {
	private static final int BAR_WIDTH = 182;
	private static final int BAR_HEIGHT = 6;
	private static final long BANNER_MILLIS = 3_000;
	private static final long FIESTA_METER_DURATION = 6 * 60 * 60 * 1000; // 6 hours
	private static final int GOLD = 0xFFFFC84A;
	private static final int PALE_GOLD = 0xFFFFE7A0;
	private static long fixtureStartTime = 0;

	private MiningXpBar() {
	}

	static String label(MiningLevels.Progress p) {
		if (p.maxed()) return "Mining " + p.level() + "  MAX";
		return String.format(Locale.ROOT, "Mining %d  %,d / %,d", p.level(), p.intoLevel(), p.needed());
	}

	/** 1.0 right after a level-up, fading to 0 over the banner time. */
	static float flash(long sinceLevelUp) {
		if (sinceLevelUp < 0 || sinceLevelUp >= BANNER_MILLIS) return 0f;
		return 1f - sinceLevelUp / (float) BANNER_MILLIS;
	}

	public static void startFiestaMeter() {
		fixtureStartTime = System.currentTimeMillis();
	}

	private static float getFiestaProgress() {
		if (fixtureStartTime == 0) return 0;
		long elapsed = System.currentTimeMillis() - fixtureStartTime;
		return Math.min(1.0f, elapsed / (float) FIESTA_METER_DURATION);
	}

	private static void drawFiestaMeter(GuiGraphicsExtractor graphics, Font font) {
		int x = 20;
		int y = graphics.guiHeight() - 60;
		int width = 180;

		// Draw background
		graphics.fill(x, y, x+width, y+25, ARGB.color(150, 0xFF1E1E1E));

		// Draw progress bar
		float progress = getFiestaProgress();
		int fillWidth = (int)(width * progress);
		int color = progress < 0.3f ? 0xFF63C84F : 
		             progress < 0.7f ? 0xFFE8D258 : 0xFFFFC84A;

		graphics.fill(x, y, x+fillWidth, y+25, ARGB.color(200, color));

		// Draw text
		long remaining = FIESTA_METER_DURATION - (System.currentTimeMillis() - fixtureStartTime);
		String timeText = formatTimeRemaining(remaining);
		graphics.text(font, "Mining Fiesta: " + timeText, x+5, y+4, 0xFFFFFFFF, true);

		// Special fireworks effect when full
		if (progress >= 1.0f) {
			drawFiestaFireworks(graphics, System.currentTimeMillis());
		}
	}

	private static String formatTimeRemaining(long millis) {
		long hours = millis / (60 * 60 * 1000);
		long minutes = (millis % (60 * 60 * 1000)) / (60 * 1000);
		if (hours > 0) return hours + "h " + minutes + "m";
		return minutes + "m";
	}

	private static void drawFiestaFireworks(GuiGraphicsExtractor graphics, long now) {
		Random random = new Random();
		int centerX = graphics.guiWidth()/2;
		int centerY = graphics.guiHeight()/6;

		for (int i = 0; i < 30; i++) {
			int x = centerX + random.nextInt(400) - 200;
			int y = centerY + random.nextInt(100) - 50;
			int color = getRandomFireworkColor(random);
			graphics.fill(x, y, x+3, y+3, ARGB.color(200, color));
		}
	}

	private static int getRandomFireworkColor(Random random) {
		int[] colors = {0xFFFF0000, 0xFF00FF00, 0xFF0000FF, 0xFFFFFF00, 0xFFFF00FF};
		return colors[random.nextInt(colors.length)];
	}

	public static void draw(GuiGraphicsExtractor graphics, Font font) {
	    MiningLevels.Progress p = MiningXp.progress();
	    long now = CasinoStyle.millis();
	    float flash = flash(MiningXp.millisSinceLevelUp());

	    int w = 200, h = 34;
	    int x = (graphics.guiWidth() - w) / 2;
	    int y = 18;
	    // x += <your miningXpOffsetX>; y += <your miningXpOffsetY>;

	    CasinoStyle.reelFrame(graphics, x, y, w, h, 1f);
	    CasinoStyle.fill(graphics, x + 4, y + 4, w - 8, h - 8, CasinoStyle.FELT, 1f);

	    // level badge: gold ring, red center
	    int bx = x + 7, by = y + 8, bw = 24, bh = 18;
	    CasinoStyle.fill(graphics, bx, by, bw, bh, CasinoStyle.GOLD, 1f);
	    CasinoStyle.fill(graphics, bx + 2, by + 2, bw - 4, bh - 4, CasinoStyle.RED, 1f);
	    String level = Integer.toString(p.level());
	    graphics.text(font, level, bx + (bw - font.width(level)) / 2, by + 5, 0xFFFFFFFF, true);

	    // label above the trough
	    int tx = x + 36, tw = w - 44;
	    graphics.text(font, label(p), tx, y + 7, 0xFFFFE7A0, true);

	    // trough + fill
	    int ty = y + 19, th = 8;
	    CasinoStyle.fill(graphics, tx - 1, ty - 1, tw + 2, th + 2, CasinoStyle.GOLD, 1f);
	    CasinoStyle.fill(graphics, tx, ty, tw, th, CasinoStyle.REEL, 1f);
	    int filled = (int) Math.round(tw * p.fraction());
	    CasinoStyle.fill(graphics, tx, ty, filled, th, flash > 0 ? CasinoStyle.PALE_GOLD : CasinoStyle.GOLD, 1f);
	    CasinoStyle.fill(graphics, tx, ty, filled, 1, CasinoStyle.PALE_GOLD, 1f);
	    for (int i = 1; i < 10; i++) CasinoStyle.fill(graphics, tx + tw * i / 10, ty + th - 2, 1, 2, 0x80000000, 1f);

	    // marquee bulbs along the top; they race on a level-up
	    CasinoStyle.bulbRow(graphics, x + 8, y + 1, w - 16, now, flash > 0 ? 50 : 180, 1f);

	    // Draw fiesta meter at bottom of screen
	    drawFiestaMeter(graphics, font);

	    if (flash > 0) {
	        String banner = "MINING LEVEL " + MiningXp.levelUpLevel() + "!";
	        graphics.pose().pushMatrix();
	        try {
	            graphics.pose().translate(graphics.guiWidth() / 2.0f, y + h + 10);
	            graphics.pose().scale(2.0f, 2.0f);
	            graphics.text(font, banner, -font.width(banner) / 2, 0,
	                    ARGB.color((int) (255 * flash), CasinoStyle.GOLD), true);
	        } finally {
	            graphics.pose().popMatrix();
	        }
	    }
	}
}