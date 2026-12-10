package dev.skysurveyor.gambler.looks;

import org.junit.jupiter.api.Test;

import dev.skysurveyor.looks.Buf;
import dev.skysurveyor.looks.El;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class GamblerPaintTest {
	@Test
	void paintsTheBoxAndReservesGroundDecorationSpace() {
		El element = new El("test", El.Kind.HUD, 0, 0, 80, 40, 80, 40, true, 0);
		Buf painted = GamblerPaint.paint(element, new GamblerPaint.Opts(0xFFFF5555, 0.85, 1000));

		assertEquals(86, painted.width());
		assertEquals(46, painted.height());
		assertNotEquals(0, painted.argb(painted.left() + 40, painted.top() + 20));
		assertEquals(10, GamblerPaint.room(true)[3]);
		assertEquals(1, GamblerPaint.room(false)[3]);
	}

	@Test
	void tokenStacksGrowIncrementallyAndStartAnotherPilePerHundredMillion() {
		assertEquals(0, GamblerPaint.tokenCount(null));
		assertEquals(0, GamblerPaint.tokenCount(Double.NaN));
		assertEquals(0, GamblerPaint.tokenCount(-10_000_000.0));
		assertEquals(0, GamblerPaint.tokenCount(9_999_999.0));
		assertEquals(1, GamblerPaint.tokenCount(10_000_000.0));
		assertEquals(9, GamblerPaint.tokenCount(99_999_999.0));
		assertEquals(10, GamblerPaint.tokenCount(100_000_000.0));
		assertEquals(11, GamblerPaint.tokenCount(110_000_000.0));
		assertEquals(20, GamblerPaint.tokenCount(200_000_000.0));
	}
}
