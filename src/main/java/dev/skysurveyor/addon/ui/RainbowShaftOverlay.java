package dev.skysurveyor.addon.ui;

import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

import dev.skysurveyor.api.look.LookEntryContext;
import dev.skysurveyor.data.CorpseType;
import dev.skysurveyor.data.ShaftNames;
import dev.skysurveyor.hud.EntryShaft;

/**
 * The shaft-entry slot machine in the Dopamine Rush style: rainbow ring, chunky candy reels, chasing lights and a
 * particle burst when lapis lands. Rolling, sounds and timing come from {@link ShaftEntryOverlay}.
 */
final class RainbowShaftOverlay {
	private static final int INK = DopamineStyle.INK;
	private static final int GOLD = DopamineStyle.GOLD;
	private static final int PALE_GOLD = DopamineStyle.PALE_GOLD;
	private static final int REEL = 0xFF07120F;
	private static Object celebratedAnimation;

	private RainbowShaftOverlay() {
	}

	static void draw(LookEntryContext context) {
		GuiGraphicsExtractor g = context.graphics();
		Font font = context.font();
		EntryShaft facts = context.shaft();
		ShaftNames names = context.names();
		boolean corpsesKnown = context.corpsesKnown();
		long elapsed = context.elapsedMillis();
		float alpha = context.alpha();
		ShaftEntryOverlay.updateAnimation(facts, corpsesKnown, elapsed);
		long stoppedAt = ShaftEntryOverlay.stoppedAt();
		if (!ShaftEntryOverlay.visible(corpsesKnown, elapsed, stoppedAt)) return;

		long now = DopamineStyle.now();
		int width = Math.min(320, Math.max(180, g.guiWidth() - 48));
		int height = 390;
		int left = (g.guiWidth() - width) / 2
				+ PristinePopupSettings.guiOffsetX(PristinePopupSettings.GuiPosition.SHAFT_ENTRY);
		int top = (g.guiHeight() - height) / 2
				+ PristinePopupSettings.guiOffsetY(PristinePopupSettings.GuiPosition.SHAFT_ENTRY);
		int white = ARGB.white(alpha);
		int alpha255 = Math.round(alpha * 255);

		GuiLayout.push(g, PristinePopupSettings.GuiPosition.SHAFT_ENTRY, font, g.guiWidth(), g.guiHeight());
		cabinet(g, left, top, width, height, now, alpha);
		marquee(g, font, left, top, width, now, alpha, alpha255);

		int innerLeft = left + 15;
		int innerWidth = width - 30;
		sectionTitle(g, font, "SHAFT TYPE", left + width / 2, top + 53, alpha255, now);
		drawTypeReel(g, font, facts, names, innerLeft, top + 63, innerWidth, elapsed, stoppedAt, alpha, white, now);

		sectionTitle(g, font, "CORPSE REELS", left + width / 2, top + 112, alpha255, now);
		drawCorpseReels(g, font, facts, innerLeft, top + 127, innerWidth, elapsed, stoppedAt, corpsesKnown, alpha, white,
				now);

		int detailWidth = (innerWidth - 10) / 2;
		drawDetail(g, font, innerLeft, top + 229, detailWidth, 38, "§6SERVER EVENT",
				ShaftEntryOverlay.serverEventText(facts.event()), white, alpha, now);
		drawDetail(g, font, innerLeft + detailWidth + 10, top + 229, detailWidth, 38, "§6STAY OR GO",
				ShaftEntryOverlay.payoutText(facts, context.verdictEnabled(), corpsesKnown), white, alpha, now);
		DopamineStyle.textFaded(g, font, "ENTRY SUMMARY", left + width / 2f, top + 274, 1f, GOLD, alpha255, false, true,
				now);

		GuiLayout.pop(g);

		// particles are spawned in screen space, so hand them the resized cabinet
		GuiLayout.Rect screen = GuiLayout.current(PristinePopupSettings.GuiPosition.SHAFT_ENTRY, font, g.guiWidth(), g.guiHeight());
		celebrate(facts, screen, elapsed, stoppedAt);
	}

	/** One burst per roll, the moment the corpse reels land. */
	private static void celebrate(EntryShaft facts, GuiLayout.Rect screen, long elapsed, long stoppedAt) {
		int left = screen.x();
		int width = screen.w();
		float size = PristinePopupSettings.guiScale(PristinePopupSettings.GuiPosition.SHAFT_ENTRY);
		int reelsTop = screen.y() + Math.round(127 * size);
		int reelsBottom = screen.y() + Math.round(223 * size);
		Object token = ShaftEntryOverlay.animationToken();
		if (token == celebratedAnimation || stoppedAt < 0 || elapsed - stoppedAt < 150) return;
		celebratedAnimation = token;
		int lapis = ShaftEntryOverlay.lapisCount(facts.corpses());
		ShaftEntryOverlay.VerdictTier tier = ShaftEntryOverlay.verdictTier(facts.verdict());
		if (lapis >= 3) {
			DopamineStyle.bigCelebration(left, reelsTop, left + width, reelsBottom);
		} else if (lapis > 0) {
			DopamineStyle.burstArea(left + 15, reelsTop, left + width - 15, reelsBottom, 20 + lapis * 25,
					0xFF4D7CFF, true);
		}
		if (tier == ShaftEntryOverlay.VerdictTier.GREAT) {
			DopamineStyle.burstArea(left + 15, screen.y() + Math.round(229 * size), left + width - 15,
					screen.y() + Math.round(267 * size), 40, DopamineStyle.GREEN, true);
		}
	}

	// ---- painters -----------------------------------------------------------------------------------------------

	private static void cabinet(GuiGraphicsExtractor g, int x, int y, int w, int h, long now, float alpha) {
		fill(g, x - 5, y - 5, w + 10, h + 10, 0xA0000000, alpha);
		fill(g, x - 4, y - 4, w + 8, h + 8, INK, alpha);
		// scrolling rainbow ring, 3px thick
		for (int i = x - 1; i < x + w + 1; i += 6) {
			int size = Math.min(6, x + w + 1 - i);
			int color = DopamineStyle.rainbow(now, (i - x) * 0.004f);
			fill(g, i, y - 1, size, 3, color, alpha);
			fill(g, i, y + h - 2, size, 3, DopamineStyle.rainbow(now, (i - x) * 0.004f + 0.5f), alpha);
		}
		for (int j = y - 1; j < y + h + 1; j += 6) {
			int size = Math.min(6, y + h + 1 - j);
			fill(g, x - 1, j, 3, size, DopamineStyle.rainbow(now, (j - y) * 0.004f + 0.25f), alpha);
			fill(g, x + w - 2, j, 3, size, DopamineStyle.rainbow(now, (j - y) * 0.004f + 0.75f), alpha);
		}
		fill(g, x + 2, y + 2, w - 4, h - 4, INK, alpha);
		fill(g, x + 3, y + 3, w - 6, h - 6, DopamineStyle.BODY, alpha);
		fill(g, x + 8, y + 8, w - 16, h - 16, INK, alpha);
		fill(g, x + 9, y + 9, w - 18, h - 18, 0xFF0F2A22, alpha);
		fill(g, x + 9, y + 9, w - 18, 2, 0x50FFFFFF, alpha);

		for (int i = 0; i < 7; i++) {
			int bulbY = y + 55 + i * 22;
			bulb(g, x + 5, bulbY, DopamineStyle.rainbow(now, i * 0.12f), alpha);
			bulb(g, x + w - 9, bulbY, DopamineStyle.rainbow(now, i * 0.12f + 0.5f), alpha);
		}

		// lever with a bouncing candy knob
		int leverX = x + w + 5;
		int bounce = (int) Math.round(Math.sin(now / 240.0) * 2);
		fill(g, leverX + 3, y + 86, 7, 58, INK, alpha);
		fill(g, leverX + 5, y + 88, 3, 54, 0xFFDADADA, alpha);
		fill(g, leverX - 1, y + 77 + bounce, 16, 16, INK, alpha);
		fill(g, leverX, y + 78 + bounce, 14, 14, DopamineStyle.RED, alpha);
		fill(g, leverX + 2, y + 80 + bounce, 5, 4, 0xFFFFB0B5, alpha);
	}

	private static void marquee(GuiGraphicsExtractor g, Font font, int x, int y, int width, long now, float alpha,
			int alpha255) {
		fill(g, x + 14, y + 12, width - 28, 32, INK, alpha);
		for (int i = x + 16; i < x + width - 16; i += 4) {
			int size = Math.min(4, x + width - 16 - i);
			fill(g, i, y + 14, size, 28, DopamineStyle.mix(DopamineStyle.rainbow(now, (i - x) * 0.005f), INK, 0.62f),
					alpha);
		}
		fill(g, x + 16, y + 14, width - 32, 2, 0x70FFFFFF, alpha);
		DopamineStyle.textFaded(g, font, "SHAFT ENTRY", x + width / 2f, y + 21, 1.6f, GOLD, alpha255, true, true, now);
		int lights = Math.max(8, (width - 34) / 14);
		for (int i = 0; i < lights; i++) {
			int bulbX = x + 20 + i * (width - 40) / Math.max(1, lights - 1);
			int color = DopamineStyle.rainbow(now, i * 0.09f);
			bulb(g, bulbX, y + 8, color, alpha);
			bulb(g, bulbX, y + 48, color, alpha);
		}
	}

	private static void sectionTitle(GuiGraphicsExtractor g, Font font, String text, int centerX, int y, int alpha255,
			long now) {
		DopamineStyle.textFaded(g, font, text, centerX, y, 1f, PALE_GOLD, alpha255, true, false, now);
	}

	private static void drawTypeReel(GuiGraphicsExtractor g, Font font, EntryShaft facts, ShaftNames names, int x,
			int y, int width, long elapsed, long stoppedAt, float alpha, int white, long now) {
		boolean landed = stoppedAt >= 0;
		reelFrame(g, x, y, width, 38, landed ? DopamineStyle.rainbow(now, 0f) : GOLD, alpha);
		fill(g, x + 4, y + 4, width - 8, 30, REEL, alpha);
		int middleWidth = width * 3 / 5;
		int middleX = x + (width - middleWidth) / 2;
		fill(g, middleX, y + 5, middleWidth, 28, 0xFF1B4A37, alpha);
		fill(g, middleX, y + 5, middleWidth, 1, DopamineStyle.rainbow(now, 0.1f), alpha);
		fill(g, middleX, y + 32, middleWidth, 1, DopamineStyle.rainbow(now, 0.6f), alpha);

		List<String> codes = names.codes();
		int index = codes.isEmpty() ? 0 : (int) (Math.max(0, elapsed) / 65 % codes.size());
		String previous = ShaftEntryOverlay.adjacentType(names, codes, index - 1);
		String next = ShaftEntryOverlay.adjacentType(names, codes, index + 1);
		int sideColor = ARGB.multiplyAlpha(0xFF8A9B90, alpha);
		center(g, font, "«  " + previous, x + width / 6, y + 14, width / 3 - 4, sideColor);
		center(g, font, "  " + next + "  »", x + width * 5 / 6, y + 14, width / 3 - 4, sideColor);

		String result;
		if (ShaftEntryOverlay.typeSpinning(elapsed)) {
			result = codes.isEmpty() ? "Rolling..." : names.coloredName(codes.get(index), "1");
		} else if (facts.type() == null) {
			result = "Searching...";
		} else {
			result = names.coloredName(facts.type(), facts.variant());
		}
		center(g, font, result, x + width / 2, y + 14, middleWidth - 8, white);
	}

	private static void drawCorpseReels(GuiGraphicsExtractor g, Font font, EntryShaft facts, int x, int y, int width,
			long elapsed, long stoppedAt, boolean corpsesKnown, float alpha, int white, long now) {
		int gap = 8;
		int reelWidth = Math.min(72, (width - gap * 3) / 4);
		int reelsWidth = reelWidth * 4 + gap * 3;
		int firstX = x + (width - reelsWidth) / 2;
		boolean landed = stoppedAt >= 0;
		for (int reel = 0; reel < 4; reel++) {
			int reelX = firstX + reel * (reelWidth + gap);
			boolean rolling = ShaftEntryOverlay.corpseSpinning(corpsesKnown);
			String result = rolling ? ShaftEntryOverlay.spinningCorpse(elapsed, reel)
					: ShaftEntryOverlay.corpseResult(facts.corpses(), reel);
			boolean winner = landed && result.equals("Lapis");
			int frameColor = winner ? DopamineStyle.rainbow(now, reel * 0.12f) : GOLD;
			int lift = winner ? (int) Math.round(Math.sin(now / 120.0 + reel)) : 0;
			reelFrame(g, reelX, y + lift, reelWidth, 96, frameColor, alpha);
			center(g, font, "§7" + String.format(Locale.ROOT, "%02d", reel + 1), reelX + reelWidth / 2, y + 4 + lift,
					reelWidth - 8, white);
			fill(g, reelX + 4, y + 17 + lift, reelWidth - 8, 74, REEL, alpha);
			fill(g, reelX + 5, y + 39 + lift, reelWidth - 10, 25, winner ? 0xFF1F5A9E : 0xFF1B4A37, alpha);
			fill(g, reelX + 5, y + 39 + lift, reelWidth - 10, 1, DopamineStyle.rainbow(now, 0.1f), alpha);
			fill(g, reelX + 5, y + 63 + lift, reelWidth - 10, 1, DopamineStyle.rainbow(now, 0.6f), alpha);

			String above = rolling ? ShaftEntryOverlay.spinningCorpse(elapsed - 65, reel)
					: ShaftEntryOverlay.adjacentCorpse(result, -1);
			String below = rolling ? ShaftEntryOverlay.spinningCorpse(elapsed + 65, reel)
					: ShaftEntryOverlay.adjacentCorpse(result, 1);
			center(g, font, above.toUpperCase(Locale.ROOT), reelX + reelWidth / 2, y + 23 + lift, reelWidth - 10,
					ARGB.multiplyAlpha(0xFF77877E, alpha));
			int resultColor = result.equals("None") ? PALE_GOLD : CorpseType.argb(result);
			center(g, font, result.toUpperCase(Locale.ROOT), reelX + reelWidth / 2, y + 46 + lift, reelWidth - 10,
					ARGB.multiplyAlpha(resultColor, alpha));
			center(g, font, below.toUpperCase(Locale.ROOT), reelX + reelWidth / 2, y + 69 + lift, reelWidth - 10,
					ARGB.multiplyAlpha(0xFF77877E, alpha));
		}
	}

	private static void drawDetail(GuiGraphicsExtractor g, Font font, int x, int y, int width, int height, String label,
			String value, int white, float alpha, long now) {
		reelFrame(g, x, y, width, height, DopamineStyle.rainbow(now, x * 0.003f), alpha);
		fill(g, x + 3, y + 3, width - 6, height - 6, 0xFF10251D, alpha);
		center(g, font, label, x + width / 2, y + 4, width - 12, white);
		center(g, font, value, x + width / 2, y + 20, width - 12, ARGB.multiplyAlpha(GOLD, alpha));
	}

	/** Chunky window: black outline, colored frame with a bright top edge and darker lip. */
	private static void reelFrame(GuiGraphicsExtractor g, int x, int y, int w, int h, int color, float alpha) {
		fill(g, x - 2, y - 2, w + 4, h + 4, INK, alpha);
		fill(g, x, y, w, h, DopamineStyle.mix(color, 0xFF000000, 0.35f), alpha);
		fill(g, x, y, w, h - 2, color, alpha);
		fill(g, x + 1, y + 1, w - 2, 1, 0x80FFFFFF, alpha);
		fill(g, x + 3, y + 3, w - 6, h - 6, INK, alpha);
	}

	private static void bulb(GuiGraphicsExtractor g, int cx, int cy, int color, float alpha) {
		fill(g, cx - 3, cy - 3, 6, 6, INK, alpha);
		fill(g, cx - 2, cy - 2, 4, 4, color, alpha);
		fill(g, cx - 1, cy - 1, 2, 2, 0xFFFFFFFF, alpha);
	}

	private static void fill(GuiGraphicsExtractor g, int x, int y, int w, int h, int color, float alpha) {
		if (w <= 0 || h <= 0) return;
		g.fill(x, y, x + w, y + h, ARGB.multiplyAlpha(color, alpha));
	}

	private static void center(GuiGraphicsExtractor g, Font font, String text, int centerX, int y, int room, int color) {
		if (room <= 0) return;
		int textWidth = font.width(text);
		float scale = textWidth <= room ? 1 : (float) room / textWidth;
		g.pose().pushMatrix();
		try {
			g.pose().translate(centerX, y);
			g.pose().scale(scale, scale);
			g.text(font, text, -textWidth / 2, 0, color, true);
		} finally {
			g.pose().popMatrix();
		}
	}
}
