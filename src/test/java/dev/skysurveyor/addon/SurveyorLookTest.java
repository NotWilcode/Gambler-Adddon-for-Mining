package dev.skysurveyor.addon;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import dev.skysurveyor.api.look.LookAddonRegistry;
import dev.skysurveyor.settings.LooksSettings;
import dev.skysurveyor.settings.SettingsList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SurveyorLookTest {
	@Test
	void registersTheLookWithSurveyor() {
		SurveyorLook addon = new SurveyorLook();
		LookAddonRegistry.register(addon);

		assertSame(addon, LookAddonRegistry.find("surveyor_addon"));
		assertEquals("Surveyor", SettingsList.label("surveyor_addon"));
		assertTrue(LooksSettings.DEFAULTS.withLook("surveyor_addon").on(LocalDate.of(2027, 6, 1)));
		assertEquals(60, addon.entryFadeInMillis());
		assertEquals(120, addon.entryFadeOutMillis());
	}
}
