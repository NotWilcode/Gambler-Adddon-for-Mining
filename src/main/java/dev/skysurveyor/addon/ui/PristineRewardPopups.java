package dev.skysurveyor.addon.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

import dev.skysurveyor.addon.ui.PristinePopupSettings.Effect;
import dev.skysurveyor.addon.SurveyorBridge;

public final class PristineRewardPopups {
	private static final Pattern PRISTINE_MESSAGE = Pattern.compile("^PRISTINE! You found (.+?) x([0-9][0-9,]*)!$");
	private static final int FADE_MILLIS = 500;
	private static final int MAX_POPUPS = 100;
	private static final int MARGIN = 20;
	private static final float ICON_SCALE = 2.0f;
	private static final int ICON_GAP = 4;
	private static final List<Popup> ACTIVE = new ArrayList<>();
	private static final Random RANDOM = new Random();

	public record Reward(String gemstone, int amount) {
		public String number() {
			return "x" + amount;
		}
	}

	private record Popup(String gemstone, int amount, PristineTier tier, int x, int y, long createdAt, int seed) {
		String number() {
			return "x" + amount;
		}
	}

	private PristineRewardPopups() {
	}

	static Reward parseReward(String message) {
		Matcher matcher = PRISTINE_MESSAGE.matcher(message);
		if (!matcher.matches()) return null;

		String gemstone = cleanGemstone(matcher.group(1));
		if (gemstone.isEmpty()) return null;

		try {
			int amount = Integer.parseInt(matcher.group(2).replace(",", ""));
			return amount > 0 ? new Reward(gemstone, amount) : null;
		} catch (NumberFormatException exception) {
			return null;
		}
	}

	static String cleanGemstone(String gemstone) {
		int start = 0;
		while (start < gemstone.length()) {
			char character = gemstone.charAt(start);
			if (Character.isWhitespace(character) || Character.getType(character) == Character.PRIVATE_USE) {
				start++;
			} else {
				break;
			}
		}
		return gemstone.substring(start).strip();
	}

	static int gemstoneColor(String gemstone) {
		String name = gemstone.toLowerCase(java.util.Locale.ROOT);
		if (name.contains("ruby")) return 0xFFE0303A;
		if (name.contains("amber")) return 0xFFFFA52B;
		if (name.contains("topaz")) return 0xFFFFD84D;
		if (name.contains("jade")) return 0xFF42C66B;
		if (name.contains("sapphire")) return 0xFF438BFF;
		if (name.contains("amethyst")) return 0xFFB36BFF;
		if (name.contains("jasper")) return 0xFFFF5F9E;
		if (name.contains("opal")) return 0xFFF2F0E8;
		if (name.contains("aquamarine")) return 0xFF52D6D1;
		if (name.contains("citrine")) return 0xFFFFB844;
		if (name.contains("onyx")) return 0xFFA8A8B5;
		if (name.contains("peridot")) return 0xFFB1D943;
		return 0xFFFFC84A;
	}

	static boolean visible(long elapsedMillis) {
		return elapsedMillis >= 0 && elapsedMillis < PristinePopupSettings.durationMillis();
	}

	static int alpha(long elapsedMillis) {
		int duration = PristinePopupSettings.durationMillis();
		if (elapsedMillis < 0 || elapsedMillis >= duration) return 0x00;
		int fadeDuration = Math.min(FADE_MILLIS, duration);
		if (elapsedMillis < duration - fadeDuration) return 0xFF;
		return (int) (0xFF * (duration - elapsedMillis) / (float) fadeDuration);
	}

	static int floatOffset(long elapsedMillis) {
		return (int) (Math.max(0, elapsedMillis) * 0.025);
	}

	static int randomCoordinate(Random random, int min, int max) {
		if (max <= min) return min;
		return min + random.nextInt(max - min + 1);
	}

	public static boolean allowMessage(String message) {
		Reward reward = parseReward(message);
		if (reward == null) return true;

		spawn(reward, false);
		return false;
	}

	/** Spawns a popup with all effects but leaves records, counts and milestones untouched. */
	static void preview(String gemstone, int amount) {
		spawn(new Reward(gemstone, amount), true);
	}

	private static void spawn(Reward reward, boolean preview) {
		Minecraft client = Minecraft.getInstance();
		Font font = client.font;
		int width = client.getWindow().getGuiScaledWidth();
		int height = client.getWindow().getGuiScaledHeight();
		int popupWidth = popupWidth(font, reward.gemstone(), reward.number());
		int popupHeight = popupHeight(font);
		int maxX = Math.max(MARGIN, width - popupWidth - MARGIN);
		int maxY = Math.max(MARGIN, height - popupHeight - MARGIN);
		PristineTier tier = PristineTier.of(reward.gemstone(), reward.amount());
		Popup popup = new Popup(reward.gemstone(), reward.amount(), tier, randomCoordinate(RANDOM, MARGIN, maxX),
				randomCoordinate(RANDOM, MARGIN, maxY), PristineEffects.nowMillis(), RANDOM.nextInt(1_000));
		if (ACTIVE.size() >= MAX_POPUPS) ACTIVE.remove(0);
		ACTIVE.add(popup);
		
		if (!preview) QuietHud.record(reward.amount());
		
		PristineEffects.onProc(reward.gemstone(), reward.amount(), tier, popup.x() + popupWidth / 2.0f,
				popup.y() + popupHeight / 2.0f, preview);
	}

	private static int popupWidth(Font font, String gemstone, String number) {
		int numberWidth = (int) Math.ceil(font.width(number) * PristinePopupSettings.numberScale());
		String icon = displayIcon(gemstone);
		int iconWidth = scaledWidth(font, icon, ICON_SCALE);
		int numberRowWidth = numberWidth + (icon.isEmpty() ? 0 : iconWidth + ICON_GAP);
		int gemstoneWidth = PristinePopupSettings.showGemstoneName()
				? scaledWidth(font, gemstone, PristinePopupSettings.nameScale())
				: 0;
		return Math.max(numberRowWidth, gemstoneWidth) + 8;
	}

	private static int popupHeight(Font font) {
		int gemstoneHeight = PristinePopupSettings.showGemstoneName()
				? (int) Math.ceil(font.lineHeight * PristinePopupSettings.nameScale()) + 2
				: 0;
		int numberHeight = (int) Math.ceil(font.lineHeight * PristinePopupSettings.numberScale());
		int iconHeight = PristinePopupSettings.showGemstoneIcon() ? (int) Math.ceil(font.lineHeight * ICON_SCALE) : 0;
		return gemstoneHeight + Math.max(numberHeight, iconHeight) + 8;
	}

	private static int scaledWidth(Font font, String text, float scale) {
		return (int) Math.ceil(font.width(text) * scale);
	}

	private static String displayIcon(String gemstone) {
		return PristinePopupSettings.showGemstoneIcon() ? SurveyorBridge.gemstoneIcon(gemstone) : "";
	}

	public static void draw(GuiGraphicsExtractor graphics, Font font) {
		long now = PristineEffects.nowMillis();
		PristineEffects.tick(now);
		ACTIVE.removeIf(popup -> !visible(now - popup.createdAt()));
		QuietHud.draw(graphics, font, now);
		if (PristinePopupSettings.zen()) {
			ACTIVE.clear();
			PristineEffects.calm();
			return;
		}

		PristineEffects.drawVignette(graphics, now);
		float[] shake = PristineEffects.shakeOffset(now);
		graphics.pose().pushMatrix();
		try {
			graphics.pose().translate(shake[0], shake[1]);
			for (Popup popup : ACTIVE) drawPopup(graphics, font, popup, now);
			PristineEffects.drawParticles(graphics, now);
			PristineEffects.drawToasts(graphics, font, now);
			PristineEffects.drawCombo(graphics, font, now);
			PristineEffects.drawBanner(graphics, font, now);
		} finally {
			graphics.pose().popMatrix();
		}
	}

	private static void drawPopup(GuiGraphicsExtractor graphics, Font font, Popup popup, long now) {
		long elapsed = now - popup.createdAt();
		int alpha = alpha(elapsed);
		if (alpha < 8) return; // vanilla text treats alpha 0-3 as opaque, so don't draw the last sliver of the fade

		boolean pop = PristinePopupSettings.isOn(Effect.POP);
		boolean styled = PristinePopupSettings.isOn(Effect.RARITY);
		PristineTier tier = popup.tier();
		float scale = pop ? PristineMotion.popScale(elapsed) : 1f;
		if (scale <= 0.02f) return;

		String number = popup.number();
		int boxWidth = popupWidth(font, popup.gemstone(), number);
		int boxHeight = popupHeight(font);
		int x = Math.min(popup.x(), Math.max(0, graphics.guiWidth() - boxWidth));
		int y = Math.max(MARGIN, Math.min(popup.y(), Math.max(0, graphics.guiHeight() - boxHeight))
				- floatOffset(elapsed));

		float amplitude = 1.5f + tier.ordinal();
		float shakeX = pop ? PristineMotion.shake(elapsed, amplitude, popup.seed()) : 0f;
		float shakeY = pop ? PristineMotion.shake(elapsed, amplitude, popup.seed() + 17) : 0f;
		float pivotX = x + boxWidth / 2.0f;
		float pivotY = y + boxHeight / 2.0f;

		graphics.pose().pushMatrix();
		try {
			graphics.pose().translate(pivotX + shakeX, pivotY + shakeY);
			graphics.pose().scale(scale, scale);
			graphics.pose().translate(-pivotX, -pivotY);

			boolean glow = styled && tier.glow();
			boolean rainbow = styled && tier.rainbow();
			if (PristinePopupSettings.showBackground()) {
				graphics.fill(x - 4, y - 3, x + boxWidth + 4, y + boxHeight + 3, ARGB.color(alpha * 3 / 4, 0xB010211B));
				if (styled && tier.ordinal() >= PristineTier.GREAT.ordinal()) {
					int outline = rainbow ? PristineMotion.rainbow(now, 0f) : 0xFFFFC84A;
					graphics.outline(x - 4, y - 3, boxWidth + 8, boxHeight + 6, ARGB.color(alpha, outline));
				}
			}

			float hue = popup.seed() * 0.07f;
			PristineText.Style nameStyle = new PristineText.Style(glow, rainbow, hue + 0.15f);
			PristineText.Style numberStyle = new PristineText.Style(glow, rainbow, hue);
			PristineText.Style iconStyle = new PristineText.Style(glow, rainbow, hue + 0.3f);

			int gemstoneY = y + 3;
			int nameHeight = PristinePopupSettings.showGemstoneName()
					? (int) Math.ceil(font.lineHeight * PristinePopupSettings.nameScale())
					: 0;
			int numberY = gemstoneY + nameHeight + (nameHeight > 0 ? 2 : 0) + 2;
			int color = ARGB.color(alpha, PristinePopupSettings.color(popup.gemstone()));
			if (PristinePopupSettings.showGemstoneName()) {
				PristineText.draw(graphics, font, popup.gemstone(), x + boxWidth / 2.0f, gemstoneY,
						PristinePopupSettings.nameScale(), color, alpha, nameStyle, now);
			}

			String icon = displayIcon(popup.gemstone());
			int numberWidth = scaledWidth(font, number, PristinePopupSettings.numberScale());
			int iconWidth = scaledWidth(font, icon, ICON_SCALE);
			int rowWidth = numberWidth + (icon.isEmpty() ? 0 : iconWidth + ICON_GAP);
			int rowLeft = x + (boxWidth - rowWidth) / 2;
			if (!icon.isEmpty()) {
				int iconHeight = (int) Math.ceil(font.lineHeight * ICON_SCALE);
				int numberHeight = (int) Math.ceil(font.lineHeight * PristinePopupSettings.numberScale());
				float iconY = numberY + Math.max(0, numberHeight - iconHeight);
				PristineText.draw(graphics, font, icon, rowLeft + iconWidth / 2.0f, iconY, ICON_SCALE, color, alpha,
						iconStyle, now);
			}
			float numberCenter = rowLeft + (icon.isEmpty() ? 0 : iconWidth + ICON_GAP) + numberWidth / 2.0f;
			String shown = pop ? "x" + PristineMotion.countUp(popup.amount(), elapsed) : number;
			PristineText.draw(graphics, font, shown, numberCenter, numberY, PristinePopupSettings.numberScale(), color,
					alpha, numberStyle, now);
		} finally {
			graphics.pose().popMatrix();
		}
	}
}
