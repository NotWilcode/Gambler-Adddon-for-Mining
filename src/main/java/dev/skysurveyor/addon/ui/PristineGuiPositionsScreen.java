package dev.skysurveyor.addon.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

import dev.skysurveyor.addon.ui.PristinePopupSettings.GuiPosition;

/**
 * Drag-and-drop layout editor. Every movable overlay is drawn at its real spot with a lifelike preview; grab one
 * with the left mouse button and put it wherever you like. Right-click an overlay to put it back.
 */
public final class PristineGuiPositionsScreen extends JuicyScreen {
	private static final String[] HINTS = { "Drag anything to move it", "Right-click one to reset it",
			"Random reward popups can't be placed" };

	/** Back to front. The big shaft cabinet goes first so small overlays stay grabbable on top of it. */
	private final List<GuiPosition> order = new ArrayList<>(List.of(GuiPosition.SHAFT_ENTRY, GuiPosition.BANNER,
			GuiPosition.MINING_XP, GuiPosition.TOASTS, GuiPosition.COMBO));
	private GuiPosition dragging;
	private int grabX;
	private int grabY;
	private int guideX = -1;
	private int guideY = -1;
	private boolean snap = true;

	public PristineGuiPositionsScreen(Screen parent) {
		super(parent, "Move GUIs");
	}

	@Override
	protected void init() {
		// pull anything that ended up off-screen (window or GUI-scale change) back into view
		for (GuiPosition position : order) {
			GuiLayout.Rect rect = GuiLayout.current(position, font, width, height);
			int nx = GuiDragMath.clamp(rect.x(), 0, Math.max(0, width - rect.w()));
			int ny = GuiDragMath.clamp(rect.y(), 0, Math.max(0, height - rect.h()));
			if (nx != rect.x() || ny != rect.y()) {
				PristinePopupSettings.setGuiOffset(position,
						PristinePopupSettings.guiOffsetX(position) + nx - rect.x(),
						PristinePopupSettings.guiOffsetY(position) + ny - rect.y());
			}
		}
	}

	private GuiPosition topmostAt(double x, double y) {
		for (int i = order.size() - 1; i >= 0; i--) {
			GuiPosition position = order.get(i);
			if (GuiLayout.current(position, font, width, height).contains(x, y)) return position;
		}
		return null;
	}

	// ---- drawing ------------------------------------------------------------------------------------------------

	@Override
	protected void drawContent(GuiGraphicsExtractor g, long now) {
		drawGrid(g, now);

		GuiPosition hover = dragging != null ? dragging : topmostAt(mouseX, mouseY);
		for (GuiPosition position : order) {
			GuiLayout.Rect rect = GuiLayout.current(position, font, width, height);
			OverlayPreviews.draw(position, g, font, rect, now);
			drawFrame(g, position, rect, position == hover, position == dragging, now);
		}

		drawControls(g, now);
		drawHints(g, now);
		drawStatus(g, width / 2f, height - 14);
	}

	private void drawGrid(GuiGraphicsExtractor g, long now) {
		for (int x = 0; x < width; x += 20) DopamineStyle.fill(g, x, 0, 1, height, 0x0EFFFFFF);
		for (int y = 0; y < height; y += 20) DopamineStyle.fill(g, 0, y, width, 1, 0x0EFFFFFF);
		DopamineStyle.fill(g, width / 2, 0, 1, height, 0x30FFC84A);
		DopamineStyle.fill(g, 0, height / 2, width, 1, 0x30FFC84A);
		if (dragging != null) {
			int guide = DopamineStyle.rainbow(now, 0f);
			if (guideX >= 0) DopamineStyle.fill(g, Math.min(guideX, width - 1), 0, 1, height, guide);
			if (guideY >= 0) DopamineStyle.fill(g, 0, Math.min(guideY, height - 1), width, 1, guide);
		}
	}

	private void drawFrame(GuiGraphicsExtractor g, GuiPosition position, GuiLayout.Rect rect, boolean hovered,
			boolean grabbed, long now) {
		int color = grabbed ? DopamineStyle.rainbow(now, position.ordinal() * 0.14f)
				: hovered ? DopamineStyle.PALE_GOLD : DopamineStyle.alpha(DopamineStyle.GOLD, 150);
		DopamineStyle.outline(g, rect.x() - 2, rect.y() - 2, rect.w() + 4, rect.h() + 4, color);
		if (hovered) DopamineStyle.outline(g, rect.x() - 3, rect.y() - 3, rect.w() + 6, rect.h() + 6, color);

		String label = position.label().toUpperCase(Locale.ROOT);
		if (grabbed) {
			label += String.format(Locale.ROOT, "   X %+d  Y %+d", PristinePopupSettings.guiOffsetX(position),
					PristinePopupSettings.guiOffsetY(position));
		}
		int tabW = font.width(label) + 10;
		int tabH = 12;
		int tabX = Math.max(0, Math.min(rect.x(), width - tabW));
		int tabY = rect.y() - tabH - 3 >= 0 ? rect.y() - tabH - 3 : rect.y() + rect.h() + 4;
		DopamineStyle.fill(g, tabX - 1, tabY - 1, tabW + 2, tabH + 2, DopamineStyle.INK);
		DopamineStyle.fill(g, tabX, tabY, tabW, tabH, grabbed ? DopamineStyle.mix(color, 0xFF000000, 0.45f)
				: hovered ? DopamineStyle.BODY_LIGHT : DopamineStyle.BODY);
		g.text(font, label, tabX + 5, tabY + 2, grabbed || hovered ? 0xFFFFFFFF : DopamineStyle.PALE_GOLD, true);
	}

	private void drawControls(GuiGraphicsExtractor g, long now) {
		int w = 108;
		int x = width - w - 8;
		int y = 8;
		button(g, "DONE", x, y, w, 18, DopamineStyle.GREEN, this::onClose);
		y += 24;
		button(g, "RESET ALL", x, y, w, 18, DopamineStyle.RED, () -> {
			PristinePopupSettings.resetAllGuiPositions();
			saved(PristinePopupSettings.save());
		});
		y += 24;
		button(g, snap ? "SNAP: ON" : "SNAP: OFF", x, y, w, 18, snap ? DopamineStyle.BLUE : 0xFF6B6F74,
				() -> snap = !snap);
	}

	private void drawHints(GuiGraphicsExtractor g, long now) {
		int lineH = font.lineHeight + 2;
		int plateW = 0;
		for (String hint : HINTS) plateW = Math.max(plateW, font.width(hint));
		plateW += 14;
		int plateH = lineH * HINTS.length + 22;
		int x = width - plateW - 8;
		int y = height - plateH - 24;
		DopamineStyle.panel(g, x, y, plateW, plateH, now);
		DopamineStyle.text(g, font, "MOVE YOUR GUIS!", x + plateW / 2f, y + 6, 1f, DopamineStyle.GOLD, true, true, now);
		for (int i = 0; i < HINTS.length; i++) {
			g.text(font, HINTS[i], x + 7, y + 18 + i * lineH, 0xFFFFFFFF, true);
		}
	}

	// ---- dragging -----------------------------------------------------------------------------------------------

	@Override
	protected boolean onPress(double x, double y, int button) {
		GuiPosition position = topmostAt(x, y);
		if (position == null) return false;
		GuiLayout.Rect rect = GuiLayout.current(position, font, width, height);

		if (button == 1) {
			PristinePopupSettings.resetGuiPosition(position);
			saved(PristinePopupSettings.save());
			GuiLayout.Rect home = GuiLayout.current(position, font, width, height);
			DopamineStyle.burstArea(home.x(), home.y(), home.x() + home.w(), home.y() + home.h(), 24,
					DopamineStyle.GOLD, true);
			DopamineStyle.pling(0.9f, 0.7f);
			return true;
		}
		if (button != 0) return false;

		dragging = position;
		grabX = (int) Math.round(x) - rect.x();
		grabY = (int) Math.round(y) - rect.y();
		order.remove(position);
		order.add(position); // bring to front
		DopamineStyle.pling(1.5f, 0.6f);
		DopamineStyle.burst((float) x, (float) y, 8, DopamineStyle.GOLD, false);
		return true;
	}

	@Override
	protected boolean onDrag(double x, double y) {
		if (dragging == null) return false;
		GuiLayout.Rect base = GuiLayout.base(dragging, font, width, height);
		int nx = (int) Math.round(x) - grabX;
		int ny = (int) Math.round(y) - grabY;
		guideX = -1;
		guideY = -1;
		if (snap) {
			int[] sx = GuiDragMath.snap(nx, base.w(), width, GuiDragMath.SNAP_DISTANCE);
			int[] sy = GuiDragMath.snap(ny, base.h(), height, GuiDragMath.SNAP_DISTANCE);
			nx = sx[0];
			guideX = sx[1];
			ny = sy[0];
			guideY = sy[1];
		}
		nx = GuiDragMath.clamp(nx, 0, Math.max(0, width - base.w()));
		ny = GuiDragMath.clamp(ny, 0, Math.max(0, height - base.h()));
		PristinePopupSettings.setGuiOffset(dragging, nx - base.x(), ny - base.y());
		return true;
	}

	@Override
	protected boolean onRelease(double x, double y) {
		if (dragging == null) return false;
		GuiLayout.Rect rect = GuiLayout.current(dragging, font, width, height);
		DopamineStyle.burstArea(rect.x(), rect.y(), rect.x() + rect.w(), rect.y() + rect.h(), 14, DopamineStyle.GOLD,
				false);
		DopamineStyle.pling(1.1f, 0.6f);
		dragging = null;
		guideX = -1;
		guideY = -1;
		saved(PristinePopupSettings.save());
		return true;
	}

	@Override
	public void onClose() {
		PristinePopupSettings.save();
		super.onClose();
	}
}
