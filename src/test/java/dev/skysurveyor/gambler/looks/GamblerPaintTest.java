package dev.skysurveyor.gambler.looks;

import org.junit.jupiter.api.Test;

import dev.skysurveyor.addon.look.Buf;
import dev.skysurveyor.addon.look.El;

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
	void tokenPilesCountOnlyCompleteHundredMillionCoinAmounts() {
		assertEquals(0, GamblerPaint.tokenPileCount(null));
		assertEquals(0, GamblerPaint.tokenPileCount(Double.NaN));
		assertEquals(0, GamblerPaint.tokenPileCount(-100_000_000.0));
		assertEquals(0, GamblerPaint.tokenPileCount(99_999_999.0));
		assertEquals(1, GamblerPaint.tokenPileCount(100_000_000.0));
		assertEquals(2, GamblerPaint.tokenPileCount(200_000_000.0));
	}
}
