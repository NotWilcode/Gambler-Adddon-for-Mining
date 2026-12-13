package dev.skysurveyor.addon.mining;

import java.util.Locale;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

import dev.skysurveyor.addon.ui.PristinePopupSettings;
import dev.skysurveyor.addon.ui.PristinePopupSettings.GuiPosition;

public final class MiningXpBar {
	private static final int BAR_WIDTH = 182;
	private static final int BAR_HEIGHT = 6;
	private static final long BANNER_MILLIS = 3_000;
	private static final int GOLD = 0xFFFFC84A;
	private static final int PALE_GOLD = 0xFFFFE7A0;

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

	public static void draw(GuiGraphicsExtractor graphics, Font font) {
		MiningLevels.Progress p = MiningXp.progress();
		int x = (graphics.guiWidth() - BAR_WIDTH) / 2 + PristinePopupSettings.guiOffsetX(GuiPosition.MINING_XP);
		int y = 22 + PristinePopupSettings.guiOffsetY(GuiPosition.MINING_XP);
		float flash = flash(MiningXp.millisSinceLevelUp());

		graphics.fill(x - 2, y - 2, x + BAR_WIDTH + 2, y + BAR_HEIGHT + 2, 0xA0000000);
		graphics.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, 0xFF10251D);
		int filled = (int) Math.round(BAR_WIDTH * p.fraction());
		graphics.fill(x, y, x + filled, y + BAR_HEIGHT, flash > 0 ? PALE_GOLD : GOLD);
		graphics.fill(x, y, x + filled, y + 1, PALE_GOLD);
		graphics.outline(x - 2, y - 2, BAR_WIDTH + 4, BAR_HEIGHT + 4, ARGB.color(0xFF, GOLD));

		String text = label(p);
		graphics.text(font, text, (graphics.guiWidth() - font.width(text)) / 2, y + BAR_HEIGHT + 4, 0xFFFFFFFF, true);

		if (flash > 0) {
			String banner = "MINING LEVEL " + MiningXp.levelUpLevel() + "!";
			graphics.pose().pushMatrix();
			try {
				graphics.pose().translate(graphics.guiWidth() / 2.0f, y + 30);
				graphics.pose().scale(2.0f, 2.0f);
				graphics.text(font, banner, -font.width(banner) / 2, 0, ARGB.color((int) (255 * flash), GOLD), true);
			} finally {
				graphics.pose().popMatrix();
			}
		}
	}
}