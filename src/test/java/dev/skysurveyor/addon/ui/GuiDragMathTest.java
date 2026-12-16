package dev.skysurveyor.addon.ui;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class GuiDragMathTest {
	@Test
	void snapsToEdgesAndCenter() {
		assertArrayEquals(new int[] { 0, 0 }, GuiDragMath.snap(3, 100, 400, 5));
		assertArrayEquals(new int[] { 300, 400 }, GuiDragMath.snap(297, 100, 400, 5));
		assertArrayEquals(new int[] { 150, 200 }, GuiDragMath.snap(147, 100, 400, 5));
		assertArrayEquals(new int[] { 60, -1 }, GuiDragMath.snap(60, 100, 400, 5));
	}

	@Test
	void scaleStaysInRangeAndOnSteps() {
		assertEquals(0.5f, GuiDragMath.scale(0.1f));
		assertEquals(2.0f, GuiDragMath.scale(9f));
		assertEquals(1.3f, GuiDragMath.scale(1.2f + GuiDragMath.SCALE_STEP));
		assertEquals(1f, GuiDragMath.scale(Float.NaN));
	}

	@Test
	void scalingKeepsTheAnchorInPlace() {
		assertEquals(100, GuiDragMath.scaledStart(100, 40, 0f, 2f));
		assertEquals(80, GuiDragMath.scaledStart(100, 40, 0.5f, 2f));
		assertEquals(120, GuiDragMath.scaledStart(100, 40, 1f, 0.5f));
	}

	@Test
	void clampHandlesOversizedBoxes() {
		assertEquals(0, GuiDragMath.clamp(-9, 0, 50));
		assertEquals(50, GuiDragMath.clamp(99, 0, 50));
		assertEquals(0, GuiDragMath.clamp(10, 0, -20));
	}
}
