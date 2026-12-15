package dev.skysurveyor.addon.mining;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MiningXpTest {
	@Test
	void parsesTheActionBarLine() {
		assertEquals(new MiningXp.Reading(42_233, 75_000),
				MiningXp.parseActionBar("530/530\u2764   +5.2 Mining (42,233/75k)   200/200"));
		assertEquals(new MiningXp.Reading(1_250, 2_500_000),
				MiningXp.parseActionBar("+12 Mining (1,250/2.5M)"));
		assertNull(MiningXp.parseActionBar("+5.2 Combat (42,233/75k)"));
		assertNull(MiningXp.parseActionBar("+5.2 Mining (56.31%)"));
	}

	@Test
	void requirementIdentifiesTheLevelAndTotal() {
		assertEquals(18, MiningLevels.levelForRequirement(75_000));
		assertEquals(43, MiningLevels.levelForRequirement(2_500_000));
		assertEquals(-1, MiningLevels.levelForRequirement(12_345));
		assertEquals(147_425L + 42_233L, MiningXp.totalFor(new MiningXp.Reading(42_233, 75_000)));
	}

    @Test
    void linesPastLevelSixtyAddToTheLevelSixtyTotal() {
        MiningXp.Reading r = MiningXp.parseActionBar("+158.8 Mining (232,386,645/0)");
        assertEquals(new MiningXp.Reading(232_386_645L, 0), r);
        assertEquals(344_059_070L, MiningXp.totalFor(r));
        assertEquals(82, MiningLevels.levelFor(344_059_070L));
    }
}

class MiningLevelsTest {
	@Test
	void totalsMatchTheTable() {
		assertEquals(50, MiningLevels.totalExp(1));
		assertEquals(522_425, MiningLevels.totalExp(20));
		assertEquals(822_425, MiningLevels.totalExp(21));
		assertEquals(35_322_425L, MiningLevels.totalExp(44));
		assertEquals(38_072_425L, MiningLevels.totalExp(45));
		assertEquals(44_072_425L, MiningLevels.totalExp(47));
		assertEquals(111_672_425L, MiningLevels.totalExp(60));
		assertEquals(7_300_000L, MiningLevels.levelExp(61));
	}

	@Test
	void levelLookupHandlesBoundaries() {
		assertEquals(0, MiningLevels.levelFor(0));
		assertEquals(0, MiningLevels.levelFor(49));
		assertEquals(1, MiningLevels.levelFor(50));
		assertEquals(19, MiningLevels.levelFor(522_424));
		assertEquals(20, MiningLevels.levelFor(522_425));
		assertEquals(60, MiningLevels.levelFor(111_672_425L));
	}

	@Test
	void progressReportsFractionIntoTheLevel() {
		MiningLevels.Progress p = MiningLevels.progress(50 + 62);
		assertEquals(1, p.level());
		assertEquals(62, p.intoLevel());
		assertEquals(125, p.needed());
		assertEquals(0.496, p.fraction(), 1e-9);
	}
}