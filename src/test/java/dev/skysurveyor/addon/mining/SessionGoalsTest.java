package dev.skysurveyor.addon.mining;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionGoalsTest {
	@Test
	void goalsAlternateBetweenProcsAndGems() {
		SessionGoals goals = new SessionGoals();
		for (int i = 0; i < 9; i++) assertFalse(goals.record(30));
		assertTrue(goals.record(30));
		assertEquals("Goal: 0 / 500 gems", goals.label());
		assertFalse(goals.record(499));
		assertTrue(goals.record(1));
		assertEquals("Goal: 0 / 25 pristines", goals.label());
	}
}
