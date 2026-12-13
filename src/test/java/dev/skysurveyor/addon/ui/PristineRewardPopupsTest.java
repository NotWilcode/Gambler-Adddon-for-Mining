package dev.skysurveyor.addon.ui;

import java.util.Random;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PristineRewardPopupsTest {
	@Test
	void parsesPristineGemstoneRewardsIncludingGroupedAmounts() {
		assertEquals(new PristineRewardPopups.Reward("Ruby", 1_250),
				PristineRewardPopups.parseReward("PRISTINE! You found Ruby x1,250!"));
		assertEquals(new PristineRewardPopups.Reward("Flawed Jade Gemstone", 31),
				PristineRewardPopups.parseReward("PRISTINE! You found \uE123 Flawed Jade Gemstone x31!"));
	}

	@Test
	void ignoresMessagesThatAreNotPristineRewardsOrHaveInvalidAmounts() {
		assertNull(PristineRewardPopups.parseReward("You found Ruby x5!"));
		assertNull(PristineRewardPopups.parseReward("PRISTINE! You found Ruby x0!"));
		assertNull(PristineRewardPopups.parseReward("PRISTINE! You found Ruby x999999999999!"));
		assertTrue(PristineRewardPopups.allowMessage("You found Ruby x5!"));
	}

	@Test
	void popupRisesThenFadesOutAfterItsLifetime() {
		assertTrue(PristineRewardPopups.visible(0));
		assertEquals(20, PristineRewardPopups.floatOffset(800));
		assertEquals(0xFF, PristineRewardPopups.alpha(1_200));
		assertTrue(PristineRewardPopups.alpha(1_550) > 0);
		assertFalse(PristineRewardPopups.visible(1_800));
		assertEquals(0, PristineRewardPopups.alpha(1_800));
	}

	@Test
	void randomPlacementStaysWithinItsAvailableRange() {
		Random random = new Random(7);
		for (int i = 0; i < 100; i++) {
			int coordinate = PristineRewardPopups.randomCoordinate(random, 12, 88);
			assertTrue(coordinate >= 12 && coordinate <= 88);
		}
		assertEquals(12, PristineRewardPopups.randomCoordinate(random, 12, 12));
	}

	@Test
	void popupSettingsClampToSupportedRanges() {
		assertEquals(1.0f, PristinePopupSettings.clampNumberScale(0.5f));
		assertEquals(8.0f, PristinePopupSettings.clampNumberScale(9.0f));
		assertEquals(4.0f, PristinePopupSettings.clampNumberScale(Float.NaN));
		assertEquals(0.5f, PristinePopupSettings.clampNameScale(0.1f));
		assertEquals(3.0f, PristinePopupSettings.clampNameScale(4.0f));
		assertEquals(500, PristinePopupSettings.clampDurationMillis(100));
		assertEquals(5_000, PristinePopupSettings.clampDurationMillis(8_000));
		assertEquals(-4_096, PristinePopupSettings.clampPositionOffset(-5_000));
		assertEquals(4_096, PristinePopupSettings.clampPositionOffset(5_000));
		assertEquals(125, PristinePopupSettings.clampPositionOffset(125));
	}

	@Test
	void gemstoneColorsUseTheirStoneAndDefaultToGoldWhenUnknown() {
		assertEquals(0xFFE0303A, PristineRewardPopups.gemstoneColor("Flawed Ruby Gemstone"));
		assertEquals(0xFF42C66B, PristineRewardPopups.gemstoneColor("Perfect Jade"));
		assertEquals(0xFFFFC84A, PristineRewardPopups.gemstoneColor("Unknown"));
	}
}
