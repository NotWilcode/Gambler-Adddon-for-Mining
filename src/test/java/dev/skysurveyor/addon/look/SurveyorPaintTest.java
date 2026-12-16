package dev.skysurveyor.addon.look;

import org.junit.jupiter.api.Test;

import dev.skysurveyor.addon.look.Buf;
import dev.skysurveyor.addon.look.El;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class SurveyorPaintTest {
	@Test
	void paintsTheBoxAndReservesGroundDecorationSpace() {
		El element = new El("test", El.Kind.HUD, 0, 0, 80, 40, 80, 40, true, 0);
		Buf painted = SurveyorPaint.paint(element, new SurveyorPaint.Opts(0xFFFF5555, 0.85, 1000));

		assertEquals(86, painted.width());
		assertEquals(46, painted.height());
		assertNotEquals(0, painted.argb(painted.left() + 40, painted.top() + 20));
		assertEquals(10, SurveyorPaint.room(true)[3]);
		assertEquals(1, SurveyorPaint.room(false)[3]);
	}
}
