package dev.brian.proficiency.game;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class GameMathTest {
	@Test
	void multiplierRoundsAndKeepsAtLeastOne() {
		assertEquals(8, GameMath.applyMultiplier(8, 1.0));
		assertEquals(12, GameMath.applyMultiplier(8, 1.5));
		assertEquals(3, GameMath.applyMultiplier(5, 0.5)); // 2.5 rounds half up
		assertEquals(1, GameMath.applyMultiplier(3, 0.1)); // 0.3 -> min 1
		assertEquals(0, GameMath.applyMultiplier(0, 2.0));
		assertEquals(0, GameMath.applyMultiplier(-4, 2.0));
	}

	@Test
	void zeroMultiplierDisablesXp() {
		assertEquals(0, GameMath.applyMultiplier(25, 0.0));
	}

	@Test
	void combatXpIsCappedByHealthBefore() {
		assertEquals(6, GameMath.combatXp(6f, 20f));
		assertEquals(3, GameMath.combatXp(50f, 3f)); // overkill counts only the health the target had
		assertEquals(1, GameMath.combatXp(0.2f, 20f)); // at least 1
		assertEquals(5, GameMath.combatXp(4.6f, 20f));
		assertEquals(0, GameMath.combatXp(0f, 20f));
		assertEquals(0, GameMath.combatXp(5f, 0f)); // already dead
		assertEquals(0, GameMath.combatXp(Float.NaN, 20f));
	}

	@Test
	void modifierDecision() {
		assertEquals(GameMath.ModifierAction.NONE, GameMath.modifierAction(false, 0, 0));
		assertEquals(GameMath.ModifierAction.REMOVE, GameMath.modifierAction(true, 0.2, 0));
		assertEquals(GameMath.ModifierAction.SET, GameMath.modifierAction(false, 0, 0.2));
		assertEquals(GameMath.ModifierAction.SET, GameMath.modifierAction(true, 0.1, 0.2));
		assertEquals(GameMath.ModifierAction.NONE, GameMath.modifierAction(true, 0.2, 0.2));
		assertEquals(GameMath.ModifierAction.NONE, GameMath.modifierAction(true, 0.2, 0.2 + 1e-12));
	}
}
