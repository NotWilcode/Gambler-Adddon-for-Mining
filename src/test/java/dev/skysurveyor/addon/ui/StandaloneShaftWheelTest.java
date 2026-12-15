package dev.skysurveyor.addon.ui;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StandaloneShaftWheelTest {
	@Test
	void detectsShaftIdsFromSidebarLinesAndIgnoresUnrelatedLines() {
		assertEquals("JADE_1", StandaloneShaftWheel.shaftId(List.of("SKYBLOCK", "1/2/3 ⛏ JADE_1")));
		assertEquals("LITT_L", StandaloneShaftWheel.shaftId(List.of("1/2/3 ⛏ LITT_L")));
		assertNull(StandaloneShaftWheel.shaftId(List.of("Area: Mineshaft", "No shaft id")));
	}

	@Test
	void parsesCorpseWidgetAndDistinguishesAnEmptyWidget() {
		List<String> lines = List.of("Header", "Frozen Corpses:", " Lapis: NOT LOOTED", " Umber: LOOTED", "Footer");

		assertTrue(StandaloneShaftWheel.hasCorpseWidget(List.of("Frozen Corpses:")));
		assertEquals(List.of("Lapis", "Umber"), StandaloneShaftWheel.corpses(lines));
		assertFalse(StandaloneShaftWheel.hasCorpseWidget(List.of("Header", "No corpses")));
	}

	@Test
	void parsesCorpsesFromAnUnorderedTabListWithOddWhitespace() {
		List<String> lines = List.of("Umber: NOT LOOTED", "Area: Mineshaft", "§9Lapis§r: §cNOT LOOTED",
				"  Umber:\u00A0LOOTED".replace("\u00A0", " "), "Frozen Corpses:", "Server: mini91GW");

		assertEquals(List.of("Lapis", "Umber", "Umber"), StandaloneShaftWheel.corpses(lines));
		assertTrue(StandaloneShaftWheel.inMineshaft(lines));
		assertEquals("UNKNOWN_mini91GW", StandaloneShaftWheel.fallbackId(lines));
	}

	@Test
	void findsShaftIdInTabLinesWithoutScoreboardPrefix() {
		assertEquals("TUNG_2", StandaloneShaftWheel.shaftId(List.of("Area: Mineshaft", "Shaft: TUNG_2")));
		assertNull(StandaloneShaftWheel.shaftId(List.of("Server: mini91GW", "Gems: 102")));
	}

	@Test
	void wheelIsVisibleOnlyDuringItsDisplayWindow() {
		assertTrue(StandaloneShaftWheel.visible(0));
		assertTrue(StandaloneShaftWheel.visible(2_999));
		assertFalse(StandaloneShaftWheel.visible(-1));
		assertFalse(StandaloneShaftWheel.visible(3_000));
	}
}
