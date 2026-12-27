package dev.skysurveyor.addon.override;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import dev.skysurveyor.Surveyor;
import dev.skysurveyor.addon.look.Buf;
import dev.skysurveyor.addon.look.El;
import dev.skysurveyor.addon.look.RainbowPaint;
import dev.skysurveyor.addon.ui.PristinePopupSettings;
import dev.skysurveyor.addon.ui.PristinePopupSettings.LookChoice;
import dev.skysurveyor.gambler.looks.GamblerPaint;
import dev.skysurveyor.hud.HudLayout;
import dev.skysurveyor.hud.HudLayout.Box;
import dev.skysurveyor.hud.HudLook;
import dev.skysurveyor.hud.HudPlace;
import dev.skysurveyor.settings.LooksSettings;

/**
 * Paints Gambler's look over Surveyor's HUD boxes and scoreboard sidebar, replacing Surveyor's own look while it is selected.
 * <p>
 * Surveyor has no add-on API for looks, so {@code LiveLooksMixin} hands its look calls to this class. It is a copy of the
 * paint-to-texture-and-blit pipeline in Surveyor's {@code LiveLooks}, with Gambler's paint code in place of the Christmas one.
 * Surveyor's own Looks settings still apply: Colour, Opacity, HUD boxes and Scoreboard.
 * <p>
 * Only touched from Surveyor mixins, so it is never loaded when Surveyor is missing. Client thread only.
 */
public final class LookOverride {
	private static final Logger LOGGER = LoggerFactory.getLogger("surveyor-addon");
	// 20 fps, like Surveyor's own looks
	private static final int FRAME = 50;
	// unused textures go after this
	private static final long KEEP = 5000;

	private static final Map<String, Tex> TEXTURES = new HashMap<>();
	private static final Frame HUD_FRAME = new Frame();
	private static int next;
	// sidebar header fill held back until the lines fill: x0, y0, x1, y1, color
	private static int[] header;
	// set when our painting threw; Surveyor's own look takes over again until the game restarts
	private static boolean failed;

	private LookOverride() {
	}

	private static final class Tex {
		final Identifier id;
		final DynamicTexture texture;
		final int w;
		final int h;
		long usedAt;

		Tex(Identifier id, DynamicTexture texture, int w, int h) {
			this.id = id;
			this.texture = texture;
			this.w = w;
			this.h = h;
		}
	}

	/** The look Gambler is painting, OFF when it should leave Surveyor's own look alone. */
	public static LookChoice choice() {
		return failed || PristinePopupSettings.zen() ? LookChoice.OFF : PristinePopupSettings.lookChoice();
	}

	public static boolean active() {
		return choice() != LookChoice.OFF;
	}

	/** Goes into Surveyor's look version, so its boxes are measured again when the choice changes. */
	public static int version() {
		return choice().ordinal();
	}

	private static LooksSettings settings() {
		return Surveyor.SETTINGS.get().looks();
	}

	/** Room the look needs past the box padding. null = the box keeps its own background. */
	public static int[] room(Box box) {
		if (!settings().isHud() || box.background == HudLayout.Background.NONE) return null;
		return room(ground(box));
	}

	private static int[] room(boolean ground) {
		return choice() == LookChoice.DOPAMINE ? RainbowPaint.room(ground) : GamblerPaint.room(ground);
	}

	// decoration along the bottom only where nothing hangs under it, so the room never moves boxes
	private static boolean ground(Box box) {
		for (Box other : Surveyor.HUD.layout().boxes) {
			if (other != box && other.stickSide == HudPlace.Side.BELOW && box.id != null && box.id.equals(other.stickTo)) return false;
		}
		return true;
	}

	/** Paints the shown boxes. Returns false when it could not, so Surveyor's look draws instead. */
	public static boolean paint(GuiGraphicsExtractor graphics, List<HudLook.Drawn> drawn, HudLook.Drawn only) {
		try {
			List<El> els = new ArrayList<>();
			float[] scales = new float[drawn.size()];
			int onlyAt = -1;
			for (int i = 0; i < drawn.size(); i++) {
				HudLook.Drawn d = drawn.get(i);
				els.add(new El("hud:" + d.box().id, El.Kind.HUD, d.bounds().x(), d.bounds().y(), d.bounds().width(), d.bounds().height(),
						d.width(), d.height(), ground(d.box()), 0));
				scales[i] = d.box().scale;
				if (d == only) onlyAt = i;
			}
			HUD_FRAME.paint(graphics, els, scales, only == null ? -1 : onlyAt);
			return true;
		} catch (Throwable error) {
			fail("hud boxes", error);
			return false;
		}
	}

	// one painted set of boxes, kept for the 50 ms frame
	private static final class Frame {
		private String key;
		private List<El> els = List.of();
		private final List<Buf> bufs = new ArrayList<>();

		// only = index to draw alone, -1 = all
		void paint(GuiGraphicsExtractor graphics, List<El> fresh, float[] scales, int only) {
			long t = Util.getMillis() / FRAME * FRAME;
			StringBuilder k = new StringBuilder().append(choice()).append(',').append(accent()).append(',').append(opacity()).append(',').append(t);
			for (El e : fresh) {
				k.append('|').append(e.id()).append(e.x()).append(',').append(e.y()).append(',').append(e.w()).append(',').append(e.h()).append(',')
						.append(e.boxWidth()).append(',').append(e.boxHeight()).append(e.ground());
			}
			if (!k.toString().equals(key)) {
				key = k.toString();
				bufs.clear();
				for (El e : fresh) {
					Buf b = paintOne(e, t);
					bufs.add(b);
					upload(e.id(), b);
				}
				els = fresh;
			}
			for (int i = 0; i < els.size(); i++) {
				if (only >= 0 && i != only) continue;
				El e = els.get(i);
				blit(graphics, e.id(), bufs.get(i), e.x(), e.y(), scales == null ? 1 : scales[i]);
			}
			sweep();
		}
	}

	private static int accent() {
		return settings().accent().rgb;
	}

	private static double opacity() {
		return settings().opacity() / 100.0;
	}

	private static Buf paintOne(El e, long t) {
		return choice() == LookChoice.DOPAMINE
				? RainbowPaint.paint(e, new RainbowPaint.Opts(accent(), opacity(), t))
				: GamblerPaint.paint(e, new GamblerPaint.Opts(accent(), opacity(), t));
	}

	/** Sidebar header fill. true = held back, drawn together with the lines. */
	public static boolean boardHeader(int x0, int y0, int x1, int y1, int color) {
		header = null;
		if (!settings().isBoard()) return false;
		header = new int[] { x0, y0, x1, y1, color };
		return true;
	}

	/** Sidebar lines fill. false = Surveyor draws vanilla and then calls headerFallback. */
	public static boolean boardLines(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1) {
		int[] head = header;
		if (head == null) return false;
		try {
			int[] room = room(true);
			int bx = head[0] - room[0] - 1;
			int by = head[1] - room[1] - 1;
			int bw = Math.max(1, x1 - bx);
			int bh = Math.max(1, y1 - by + room[3] + 1);
			El e = new El("board", El.Kind.BOARD, bx, by, bw, bh, bw, bh, true, y0 - by);
			Buf b = paintOne(e, Util.getMillis() / FRAME * FRAME);
			upload(e.id(), b);
			blit(graphics, e.id(), b, bx, by, 1);
			header = null;
			sweep();
			return true;
		} catch (Throwable error) {
			fail("scoreboard", error);
			return false;
		}
	}

	/** True while a sidebar header fill is held back, even if the look has since failed. */
	public static boolean holdsHeader() {
		return header != null;
	}

	/** The lines fill went vanilla after the header was held back, so the header goes vanilla too. */
	public static void headerFallback(GuiGraphicsExtractor graphics) {
		int[] head = header;
		header = null;
		if (head != null) graphics.fill(head[0], head[1], head[2], head[3], head[4]);
	}

	private static void fail(String what, Throwable error) {
		if (!failed) LOGGER.warn("Gambler's look failed on the {}; going back to Surveyor's own look", what, error);
		failed = true;
	}

	private static void upload(String key, Buf b) {
		Tex tex = TEXTURES.get(key);
		if (tex == null || tex.w != b.width() || tex.h != b.height()) {
			if (tex != null) Minecraft.getInstance().getTextureManager().release(tex.id);
			Identifier id = Identifier.fromNamespaceAndPath("surveyor_addon", "looks/" + next++);
			NativeImage image = new NativeImage(NativeImage.Format.RGBA, b.width(), b.height(), false);
			DynamicTexture texture = new DynamicTexture(() -> "Gambler looks", image);
			Minecraft.getInstance().getTextureManager().register(id, texture);
			tex = new Tex(id, texture, b.width(), b.height());
			TEXTURES.put(key, tex);
		}
		NativeImage pixels = tex.texture.getPixels();
		if (pixels == null) return;
		for (int y = 0; y < b.height(); y++) {
			for (int x = 0; x < b.width(); x++) pixels.setPixel(x, y, b.argb(x, y));
		}
		tex.texture.upload();
		tex.usedAt = Util.getMillis();
	}

	private static void blit(GuiGraphicsExtractor graphics, String key, Buf b, int x, int y, float scale) {
		Tex tex = TEXTURES.get(key);
		if (tex == null || b == null) return;
		tex.usedAt = Util.getMillis();
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(scale, scale);
		graphics.blit(RenderPipelines.GUI_TEXTURED, tex.id, -b.left(), -b.top(), 0, 0, b.width(), b.height(), b.width(), b.height());
		graphics.pose().popMatrix();
	}

	private static void sweep() {
		long now = Util.getMillis();
		for (Iterator<Tex> it = TEXTURES.values().iterator(); it.hasNext();) {
			Tex tex = it.next();
			if (now - tex.usedAt < KEEP) continue;
			Minecraft.getInstance().getTextureManager().release(tex.id);
			it.remove();
		}
	}
}
