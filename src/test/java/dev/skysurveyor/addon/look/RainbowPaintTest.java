package dev.skysurveyor.addon.look;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

import dev.skysurveyor.addon.look.Buf;
import dev.skysurveyor.addon.look.El;

class RainbowPaintTest {
	@Test
	void paintsTheBoxAndReservesGroundDecorationSpace() {
		El element = new El("test", El.Kind.HUD, 0, 0, 80, 40, 80, 40, true, 0);
		Buf painted = RainbowPaint.paint(element, new RainbowPaint.Opts(0xFFFF5555, 0.85, 1000));

		assertEquals(86, painted.width());
		assertEquals(46, painted.height());
		assertNotEquals(0, painted.argb(painted.left() + 40, painted.top() + 20));
		assertEquals(10, RainbowPaint.room(true)[3]);
		assertEquals(1, RainbowPaint.room(false)[3]);
	}

	@Test
	void animatesOverTime() {
		El element = new El("test", El.Kind.HUD, 0, 0, 80, 40, 80, 40, true, 0);
		Buf early = RainbowPaint.paint(element, new RainbowPaint.Opts(0xFFFF5555, 1.0, 0));
		Buf later = RainbowPaint.paint(element, new RainbowPaint.Opts(0xFFFF5555, 1.0, 700));

		// the rainbow strip along the top scrolls, so the same pixel changes color
		assertNotEquals(early.argb(early.left() + 20, early.top() + 2), later.argb(later.left() + 20, later.top() + 2));
	}
}
