package dev.skysurveyor.gambler.hud;

import java.util.List;

import org.junit.jupiter.api.Test;

import dev.skysurveyor.detection.Corpse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GamblerEntrySlotTest {
	@Test
	void reelsStartImmediatelyAndSettleWhenCorpseDataArrives() {
		assertTrue(GamblerEntrySlot.typeSpinning(0));
		assertFalse(GamblerEntrySlot.typeSpinning(200));
		assertTrue(GamblerEntrySlot.corpseSpinning(false));
		assertFalse(GamblerEntrySlot.corpseSpinning(true));
	}

	@Test
	void corpseReelsShowRealTypesAndEmptySlots() {
		List<Corpse> corpses = List.of(new Corpse("Lapis", false), new Corpse("Vanguard", false));
		assertEquals("Lapis", GamblerEntrySlot.corpseResult(corpses, 0));
		assertEquals("Vanguard", GamblerEntrySlot.corpseResult(corpses, 1));
		assertEquals("None", GamblerEntrySlot.corpseResult(corpses, 2));
	}

	@Test
	void eventPanelUsesOnlyTheTrackedServerEvent() {
		assertEquals("Fortunate Freezing", GamblerEntrySlot.serverEventText("Fortunate Freezing"));
		assertEquals("No server event", GamblerEntrySlot.serverEventText(null));
	}

	@Test
	void slotDisappearsOneSecondAfterTheCorpseReelsStop() {
		assertTrue(GamblerEntrySlot.visible(false, 5_000, -1));
		assertTrue(GamblerEntrySlot.visible(true, 5_999, 5_000));
		assertFalse(GamblerEntrySlot.visible(true, 6_000, 5_000));
	}

	@Test
	void lapisCountAndVerdictSelectTheResultCues() {
		assertEquals(4, GamblerEntrySlot.lapisCount(List.of(new Corpse("Lapis", false), new Corpse("Lapis", false),
				new Corpse("Lapis", false), new Corpse("Lapis", false), new Corpse("Lapis", false))));
		assertEquals(GamblerEntrySlot.VerdictTier.GREAT, GamblerEntrySlot.verdictTier("§aMine: +1.3M §7over leaving"));
		assertEquals(GamblerEntrySlot.VerdictTier.GOOD, GamblerEntrySlot.verdictTier("§eYour call: +612.3k §7over leaving"));
		assertEquals(GamblerEntrySlot.VerdictTier.BAD, GamblerEntrySlot.verdictTier("§cSkip: -69.7k §7over leaving"));
		assertNull(GamblerEntrySlot.verdictTier("§7Mine or skip: after enough shaft data"));
	}

	@Test
	void tokenPilesCountOnlyCompleteHundredMillionCoinAmounts() {
		assertEquals(0, GamblerEntrySlot.tokenPileCount(null));
		assertEquals(0, GamblerEntrySlot.tokenPileCount(-100_000_000.0));
		assertEquals(0, GamblerEntrySlot.tokenPileCount(99_999_999.0));
		assertEquals(1, GamblerEntrySlot.tokenPileCount(100_000_000.0));
		assertEquals(2, GamblerEntrySlot.tokenPileCount(200_000_000.0));
	}
}
