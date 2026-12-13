package dev.skysurveyor.addon.ui;

import java.util.List;

import org.junit.jupiter.api.Test;

import dev.skysurveyor.detection.Corpse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShaftEntryOverlayTest {
	@Test
	void reelsStartImmediatelyAndSettleWhenCorpseDataArrives() {
		assertTrue(ShaftEntryOverlay.typeSpinning(0));
		assertFalse(ShaftEntryOverlay.typeSpinning(200));
		assertTrue(ShaftEntryOverlay.corpseSpinning(false));
		assertFalse(ShaftEntryOverlay.corpseSpinning(true));
	}

	@Test
	void corpseReelsShowRealTypesAndEmptySlots() {
		List<Corpse> corpses = List.of(new Corpse("Lapis", false), new Corpse("Vanguard", false));
		assertEquals("Lapis", ShaftEntryOverlay.corpseResult(corpses, 0));
		assertEquals("Vanguard", ShaftEntryOverlay.corpseResult(corpses, 1));
		assertEquals("None", ShaftEntryOverlay.corpseResult(corpses, 2));
	}

	@Test
	void eventPanelUsesOnlyTheTrackedServerEvent() {
		assertEquals("Fortunate Freezing", ShaftEntryOverlay.serverEventText("Fortunate Freezing"));
		assertEquals("No server event", ShaftEntryOverlay.serverEventText(null));
	}

	@Test
	void slotDisappearsTwoSecondsAfterTheCorpseReelsStop() {
		assertTrue(ShaftEntryOverlay.visible(false, 5_000, -1));
		assertTrue(ShaftEntryOverlay.visible(true, 6_999, 5_000));
		assertFalse(ShaftEntryOverlay.visible(true, 7_000, 5_000));
	}

	@Test
	void lapisCountAndVerdictSelectTheResultCues() {
		assertEquals(4, ShaftEntryOverlay.lapisCount(List.of(new Corpse("Lapis", false), new Corpse("Lapis", false),
				new Corpse("Lapis", false), new Corpse("Lapis", false), new Corpse("Lapis", false))));
		assertEquals(ShaftEntryOverlay.VerdictTier.GREAT, ShaftEntryOverlay.verdictTier("§aMine: +1.3M §7over leaving"));
		assertEquals(ShaftEntryOverlay.VerdictTier.GOOD, ShaftEntryOverlay.verdictTier("§eYour call: +612.3k §7over leaving"));
		assertEquals(ShaftEntryOverlay.VerdictTier.BAD, ShaftEntryOverlay.verdictTier("§cSkip: -69.7k §7over leaving"));
		assertNull(ShaftEntryOverlay.verdictTier("§7Mine or skip: after enough shaft data"));
	}

}
