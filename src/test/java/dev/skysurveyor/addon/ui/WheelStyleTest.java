package dev.skysurveyor.addon.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import dev.skysurveyor.addon.ui.PristinePopupSettings.LookChoice;
import dev.skysurveyor.addon.ui.PristinePopupSettings.WheelChoice;

class WheelStyleTest {
	@Test
	void autoFollowsTheActiveLookAndOverridesWin() {
		assertTrue(WheelStyle.dopamine(WheelChoice.AUTO, true));
		assertFalse(WheelStyle.dopamine(WheelChoice.AUTO, false));
		assertTrue(WheelStyle.dopamine(WheelChoice.DOPAMINE, false));
		assertFalse(WheelStyle.dopamine(WheelChoice.GAMBLER, true));
	}

	@Test
	void onlyTheGamblerLookIsTheCasinoWheel() {
		assertTrue(WheelStyle.lookIsDopamine(LookChoice.OFF));
		assertTrue(WheelStyle.lookIsDopamine(LookChoice.DOPAMINE));
		assertFalse(WheelStyle.lookIsDopamine(LookChoice.GAMBLER));
	}

	@Test
	void lookChoiceReadsSavedValuesAndFallsBackToSurveyor() {
		assertEquals(LookChoice.GAMBLER, PristinePopupSettings.readLookChoice(" gambler "));
		assertEquals(LookChoice.DOPAMINE, PristinePopupSettings.readLookChoice("DOPAMINE"));
		assertEquals(LookChoice.OFF, PristinePopupSettings.readLookChoice("christmas"));
		assertEquals(LookChoice.OFF, PristinePopupSettings.readLookChoice(null));
	}
}
