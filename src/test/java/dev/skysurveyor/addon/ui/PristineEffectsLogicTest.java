package dev.skysurveyor.addon.ui;

import java.util.Properties;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PristineEffectsLogicTest {
	@Test
	void tiersFollowAmountAndGemGrade() {
		assertEquals(PristineTier.COMMON, PristineTier.of("Ruby", 49));
		assertEquals(PristineTier.UNCOMMON, PristineTier.of("Ruby", 50));
		assertEquals(PristineTier.UNCOMMON, PristineTier.of("Ruby", 99));
		assertEquals(PristineTier.GREAT, PristineTier.of("Ruby", 100));
		assertEquals(PristineTier.GREAT, PristineTier.of("Ruby", 149));
		assertEquals(PristineTier.JACKPOT, PristineTier.of("Ruby", 150));
		assertEquals(PristineTier.UNCOMMON, PristineTier.of("Perfect Ruby Gemstone", 40));
		assertEquals(PristineTier.COMMON, PristineTier.of("Flawed Ruby Gemstone", 40));
		assertEquals(PristineTier.JACKPOT, PristineTier.of("Flawless Jade Gemstone", 5_000));
	}

	@Test
	void comboBuildsWithinTheWindowAndExpiresOnce() {
		PristineCombo combo = new PristineCombo();
		assertEquals(1, combo.hit(1_000));
		assertEquals(2, combo.hit(9_000));
		assertEquals(3, combo.hit(18_999));
		assertEquals(3, combo.count(28_998));
		assertEquals(0, combo.count(28_999));
		assertEquals(0, combo.takeExpired(28_998));
		assertEquals(3, combo.takeExpired(29_000));
		assertEquals(0, combo.takeExpired(29_001));
		assertEquals(1, combo.hit(40_000));
	}

	@Test
	void comboPitchRisesBySemitonesAndCapsAtTwo() {
		assertEquals(0.7f, PristineCombo.pitch(1), 1e-5f);
		assertEquals(0.7f * (float) Math.pow(2, 1 / 12.0), PristineCombo.pitch(2), 1e-5f);
		assertEquals(1.4f, PristineCombo.pitch(13), 1e-4f);
		assertEquals(2.0f, PristineCombo.pitch(100), 1e-5f);
	}

	@Test
	void comboGetsBiggerAndRedder() {
		assertEquals(1f, PristineCombo.scale(1), 1e-5f);
		assertTrue(PristineCombo.scale(6) > PristineCombo.scale(3));
		assertEquals(2.5f, PristineCombo.scale(100), 1e-5f);
		assertEquals(0xFFFFC84A, PristineCombo.color(1));
		assertEquals(0xFFFF2A2A, PristineCombo.color(10));
		assertTrue(((PristineCombo.color(5) >> 8) & 255) < ((PristineCombo.color(2) >> 8) & 255));
	}

	@Test
	void popInOvershootsThenSettles() {
		assertEquals(0f, PristineMotion.popScale(0), 1e-5f);
		assertEquals(1.3f, PristineMotion.popScale(PristineMotion.POP_PEAK_MILLIS), 1e-4f);
		assertEquals(1f, PristineMotion.popScale(PristineMotion.POP_MILLIS), 1e-5f);
		assertTrue(PristineMotion.popScale(100) < 1.3f);
		assertTrue(PristineMotion.popScale(200) > 1f && PristineMotion.popScale(200) < 1.3f);
	}

	@Test
	void shakeDiesOutAndCountUpReachesTheAmount() {
		assertEquals(0f, PristineMotion.shake(PristineMotion.SHAKE_MILLIS, 5f, 3), 1e-6f);
		assertEquals(0f, PristineMotion.shake(-1, 5f, 3), 1e-6f);
		assertEquals(1, PristineMotion.countUp(1_250, 0));
		assertTrue(PristineMotion.countUp(1_250, 200) > 1 && PristineMotion.countUp(1_250, 200) < 1_250);
		assertEquals(1_250, PristineMotion.countUp(1_250, PristineMotion.COUNT_UP_MILLIS));
		assertEquals(1, PristineMotion.countUp(1, 100));
	}

	@Test
	void flashAttacksFastThenDecays() {
		assertEquals(0f, PristineMotion.flash(-5, 1f), 1e-6f);
		assertEquals(1f, PristineMotion.flash(50, 1f), 1e-5f);
		assertTrue(PristineMotion.flash(200, 1f) < 1f);
		assertEquals(0f, PristineMotion.flash(PristineMotion.FLASH_MILLIS, 1f), 1e-6f);
		assertEquals(0.5f, PristineMotion.flash(50, 0.5f), 1e-5f);
	}

	@Test
	void rainbowProducesOpaqueDistinctColors() {
		assertEquals(0xFF, PristineMotion.hsv(0f, 1f, 1f) >>> 24);
		assertEquals(0xFFFF0000, PristineMotion.hsv(0f, 1f, 1f));
		assertEquals(0xFF00FF00, PristineMotion.hsv(1f / 3f, 1f, 1f));
		assertTrue(PristineMotion.rainbow(0, 0f) != PristineMotion.rainbow(600, 0f));
	}

	@Test
	void recordsOnlyAnnounceBeatenRecordsNotTheFirstOne() {
		PristineRecords records = new PristineRecords();
		assertFalse(records.offerProc("Ruby", 100));
		assertFalse(records.offerProc("Ruby", 50));
		assertTrue(records.offerProc("Jade", 200));
		assertEquals("Jade", records.bestProcGem());
		assertEquals(200, records.bestProc());

		assertFalse(records.offerCombo(1));
		assertFalse(records.offerCombo(3));
		assertTrue(records.offerCombo(4));
		assertFalse(records.offerCombo(4));

		assertFalse(records.offerCoinsPerHour(Double.NaN));
		assertFalse(records.offerCoinsPerHour(5_000_000));
		assertTrue(records.offerCoinsPerHour(6_000_000));
		assertEquals(1, records.recordPristine());
	}

	@Test
	void recordsSurviveASaveAndLoadRoundTrip() {
		PristineRecords records = new PristineRecords();
		records.offerProc("Perfect Ruby Gemstone", 1_250);
		records.offerCombo(7);
		records.offerCoinsPerHour(12_500_000.5);
		records.recordPristine();
		records.recordPristine();

		PristineRecords loaded = PristineRecords.fromProperties(records.toProperties());
		assertEquals(1_250, loaded.bestProc());
		assertEquals("Perfect Ruby Gemstone", loaded.bestProcGem());
		assertEquals(7, loaded.bestCombo());
		assertEquals(12_500_000.5, loaded.bestCoinsPerHour(), 1e-6);
		assertEquals(2, loaded.totalPristines());
	}

	@Test
	void corruptRecordsFallBackToZero() {
		Properties properties = new Properties();
		properties.setProperty("bestProc", "lots");
		properties.setProperty("bestCombo", "-4");
		properties.setProperty("bestCoinsPerHour", "NaN");
		PristineRecords loaded = PristineRecords.fromProperties(properties);
		assertEquals(0, loaded.bestProc());
		assertEquals(0, loaded.bestCombo());
		assertEquals(0.0, loaded.bestCoinsPerHour());
		assertEquals(0, loaded.totalPristines());
	}

	@Test
	void coinMilestonesAreOneMillionThenEveryHundredMillion() {
		assertNull(PristineMilestones.coins(0, 999_999));
		assertEquals("MILLIONAIRE", PristineMilestones.coins(0, 1_000_000).title());
		assertNull(PristineMilestones.coins(1_000_000, 99_999_999));
		assertEquals("100M COINS", PristineMilestones.coins(99_999_999, 100_000_000).title());
		assertEquals("300M COINS", PristineMilestones.coins(150_000_000, 310_000_000).title());
		assertEquals("BILLIONAIRE", PristineMilestones.coins(900_000_000, 1_000_000_000).title());
		assertNull(PristineMilestones.coins(5_000_000, 2_000_000));
		assertNull(PristineMilestones.coins(0, Double.NaN));
	}

	@Test
	void pristineMilestonesFireEveryHundredWithAGrandOneEveryFiveHundred() {
		assertNull(PristineMilestones.pristine(98, 99));
		assertNotNull(PristineMilestones.pristine(99, 100));
		assertEquals("100 PRISTINES", PristineMilestones.pristine(99, 100).title());
		assertFalse(PristineMilestones.pristine(99, 100).grand());
		assertNull(PristineMilestones.pristine(100, 101));
		assertEquals("200 PRISTINES", PristineMilestones.pristine(199, 200).title());
		assertFalse(PristineMilestones.pristine(399, 400).grand());
		assertTrue(PristineMilestones.pristine(499, 500).grand());
		assertEquals("500 PRISTINES!!!", PristineMilestones.pristine(499, 500).title());
		assertTrue(PristineMilestones.pristine(999, 1_000).grand());
		assertFalse(PristineMilestones.pristine(599, 600).grand());
	}

	@Test
	void compactFormatsCoinAmounts() {
		assertEquals("1M", PristineMilestones.compact(1_000_000));
		assertEquals("1.5B", PristineMilestones.compact(1_500_000_000));
		assertEquals("12.3k", PristineMilestones.compact(12_300));
		assertEquals("0", PristineMilestones.compact(0));
	}
}
