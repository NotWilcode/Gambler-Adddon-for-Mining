package dev.skysurveyor.addon.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import dev.skysurveyor.addon.ui.PristinePopupSettings.WheelChoice;

class WheelStyleTest {
	@Test
	void autoFollowsTheActiveLookAndOverridesWin() {
		assertTrue(WheelStyle.dopamine(WheelChoice.AUTO, true));
		assertFalse(WheelStyle.dopamine(WheelChoice.AUTO, false));
		assertTrue(WheelStyle.dopamine(WheelChoice.DOPAMINE, false));
		assertFalse(WheelStyle.dopamine(WheelChoice.GAMBLER, true));
	}
}
