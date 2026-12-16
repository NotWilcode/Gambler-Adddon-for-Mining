package dev.skysurveyor.addon.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Base for the add-on's screens. Draws everything itself (no vanilla widgets) in the {@link DopamineStyle} look and
 * handles clicks through regions registered while drawing. All mouse API usage lives here, so if a Minecraft update
 * changes the mouse event signatures this is the only file to touch.
 */
public abstract class JuicyScreen extends Screen {
	private record Region(int x, int y, int w, int h, Runnable left, Runnable right) {
		boolean contains(double px, double py) {
			return px >= x && px < x + w && py >= y && py < y + h;
		}

		int key() {
			return x * 7919 + y;
		}
	}

	protected final Screen parent;
	protected int mouseX;
	protected int mouseY;
	protected long frameNow;
	private final List<Region> regions = new ArrayList<>();
	private final Map<Integer, Long> clickedAt = new HashMap<>();
	private final Map<String, Long> flippedAt = new HashMap<>();
	private final long openedAt = DopamineStyle.now();
	private String status = "";
	private boolean statusOk = true;
	private long statusAt = -100_000;
	private boolean popping;
	private float fitScale = 1f;
	private float fitCenterX;
	private float fitCenterY;
	private int rawMouseX;
	private int rawMouseY;

	protected JuicyScreen(Screen parent, String title) {
		super(Component.literal(title));
		this.parent = parent;
	}

	/** Draw the screen here. Use the helpers below for anything clickable. */
	protected abstract void drawContent(GuiGraphicsExtractor graphics, long now);

	/** Called for a left/right press that no button took. Return true if handled. */
	protected boolean onPress(double x, double y, int button) {
		return false;
	}

	protected boolean onDrag(double x, double y) {
		return false;
	}

	protected boolean onRelease(double x, double y) {
		return false;
	}

	protected boolean onScroll(double x, double y, double amount) {
		return false;
	}

	// ---- rendering --------------------------------------------------------------------------------------------

	@Override
	public final void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		this.mouseX = mouseX;
		this.mouseY = mouseY;
		this.rawMouseX = mouseX;
		this.rawMouseY = mouseY;
		this.frameNow = DopamineStyle.now();
		regions.clear();
		DopamineStyle.fill(graphics, 0, 0, width, height, 0x66000000);
		drawContent(graphics, frameNow);
		DopamineStyle.drawParticles(graphics, frameNow);
	}

	/**
	 * Scales everything drawn until {@link #endPop} around (centerX, centerY): the proc-popup overshoot when the
	 * screen opens, and a shrink-to-fit when the panel is taller than the window. Mouse coordinates are mapped
	 * through the fit scale so clicks still land on what you see.
	 */
	protected final void beginPop(GuiGraphicsExtractor graphics, float centerX, float centerY, float panelHeight) {
		fitScale = panelHeight > height - 6 ? Math.max(0.4f, (height - 6f) / panelHeight) : 1f;
		fitCenterX = centerX;
		fitCenterY = centerY;
		mouseX = (int) Math.round(mapX(rawMouseX));
		mouseY = (int) Math.round(mapY(rawMouseY));

		long elapsed = frameNow - openedAt;
		float pop = elapsed >= 280 ? 1f : Math.max(0.3f, Math.min(1.15f, DopamineStyle.pop(elapsed)));
		float scale = pop * fitScale;
		if (scale == 1f) {
			popping = false;
			return;
		}
		graphics.pose().pushMatrix();
		graphics.pose().translate(centerX, centerY);
		graphics.pose().scale(scale, scale);
		graphics.pose().translate(-centerX, -centerY);
		popping = true;
	}

	private double mapX(double value) {
		return (value - fitCenterX) / fitScale + fitCenterX;
	}

	private double mapY(double value) {
		return (value - fitCenterY) / fitScale + fitCenterY;
	}

	protected final void endPop(GuiGraphicsExtractor graphics) {
		if (popping) {
			graphics.pose().popMatrix();
			popping = false;
		}
	}

	protected final long sinceOpen() {
		return frameNow - openedAt;
	}

	// ---- widgets ---------------------------------------------------------------------------------------------

	protected final boolean hovered(int x, int y, int w, int h) {
		return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
	}

	/** Chunky button. {@code color} is its candy color. */
	protected final void button(GuiGraphicsExtractor graphics, String label, int x, int y, int w, int h, int color,
			Runnable action) {
		Region region = new Region(x, y, w, h, () -> {
			clickedAt.put(x * 7919 + y, frameNow);
			DopamineStyle.pling(1.25f, 0.6f);
			DopamineStyle.burst(x + w / 2f, y + h / 2f, 10, color, false);
			action.run();
		}, null);
		regions.add(region);
		long since = frameNow - clickedAt.getOrDefault(region.key(), -10_000L);
		DopamineStyle.button(graphics, font, x, y, w, h, label, color, region.contains(mouseX, mouseY), since < 110,
				frameNow);
	}

	/** Whole row is clickable; knob slides when flipped. */
	protected final void toggleRow(GuiGraphicsExtractor graphics, String id, String label, int x, int y, int w, int h,
			boolean on, Runnable flip) {
		Region region = new Region(x, y, w, h, () -> {
			flippedAt.put(id, frameNow);
			DopamineStyle.pling(on ? 0.8f : 1.55f, 0.7f);
			DopamineStyle.burst(x + w - 26, y + h / 2f, on ? 6 : 16, on ? DopamineStyle.RED : DopamineStyle.GREEN,
					false);
			flip.run();
		}, null);
		regions.add(region);
		boolean hover = region.contains(mouseX, mouseY);
		DopamineStyle.rowPlate(graphics, x, y, w, h, hover);
		DopamineStyle.shadowText(graphics, font, label, x + 6, y + (h - font.lineHeight) / 2 + 1,
				hover ? DopamineStyle.PALE_GOLD : 0xFFFFFFFF);
		float t = DopamineStyle.clamp01((frameNow - flippedAt.getOrDefault(id, -10_000L)) / 160f);
		float eased = t * t * (3f - 2f * t);
		float knob = t >= 1f ? (on ? 1f : 0f) : (on ? eased : 1f - eased);
		int toggleW = 40;
		int toggleH = Math.min(14, h - 4);
		DopamineStyle.toggle(graphics, font, x + w - toggleW - 6, y + (h - toggleH) / 2, toggleW, toggleH, on, knob,
				hover);
	}

	/** Label on the left, "-" value "+" on the right. */
	protected final void stepperRow(GuiGraphicsExtractor graphics, String label, String value, int x, int y, int w,
			int h, Runnable minus, Runnable plus) {
		DopamineStyle.rowPlate(graphics, x, y, w, h, false);
		DopamineStyle.shadowText(graphics, font, label, x + 6, y + (h - font.lineHeight) / 2 + 1, 0xFFFFFFFF);
		int buttonW = 22;
		int buttonH = h - 4;
		int plusX = x + w - buttonW - 4;
		int minusX = plusX - 74 - buttonW;
		button(graphics, "-", minusX, y + 2, buttonW, buttonH, DopamineStyle.RED, minus);
		button(graphics, "+", plusX, y + 2, buttonW, buttonH, DopamineStyle.GREEN, plus);
		DopamineStyle.text(graphics, font, value, minusX + buttonW + 37, y + (h - font.lineHeight) / 2f + 1, 1f,
				DopamineStyle.GOLD, false, false, frameNow);
	}

	// ---- status line ------------------------------------------------------------------------------------------

	protected final void saved(boolean ok) {
		status = ok ? "SAVED!" : "SAVE FAILED - see latest.log";
		statusOk = ok;
		statusAt = frameNow;
	}

	protected final void drawStatus(GuiGraphicsExtractor graphics, float centerX, float y) {
		long age = frameNow - statusAt;
		if (age < 0 || age > 1_600 || status.isEmpty()) return;
		long left = 1_600 - age;
		int alpha = left < 400 ? (int) (255 * left / 400) : 255;
		float scale = 1f + 0.35f * Math.max(0f, 1f - age / 200f);
		DopamineStyle.textFaded(graphics, font, status, centerX, y - (scale - 1f) * font.lineHeight / 2f, scale,
				statusOk ? DopamineStyle.GREEN : DopamineStyle.RED, alpha, statusOk, false, frameNow);
	}

	// ---- input ------------------------------------------------------------------------------------------------

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double x = mapX(event.x());
		double y = mapY(event.y());
		int button = event.button();
		for (int i = regions.size() - 1; i >= 0; i--) {
			Region region = regions.get(i);
			if (!region.contains(x, y)) continue;
			Runnable action = button == 0 ? region.left() : button == 1 ? region.right() : null;
			if (action != null) action.run();
			return true;
		}
		return onPress(x, y, button) || super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		return onScroll(mapX(x), mapY(y), scrollY) || super.mouseScrolled(x, y, scrollX, scrollY);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		return onDrag(event.x(), event.y()) || super.mouseDragged(event, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		return onRelease(event.x(), event.y()) || super.mouseReleased(event);
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
