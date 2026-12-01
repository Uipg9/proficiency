package dev.brian.proficiency.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SkillBonusesTest {
	private static final double EPS = 1e-9;
	private final SkillBonuses b = new SkillBonuses(ProficiencyConfig.defaults());

	@Test
	void fraction() {
		assertEquals(0.0, b.fraction(1), EPS);
		assertEquals(24.0 / 49.0, b.fraction(25), EPS);
		assertEquals(1.0, b.fraction(50), EPS);
		assertEquals(0.0, b.fraction(0), EPS);
		assertEquals(1.0, b.fraction(99), EPS);
	}

	@Test
	void levelOneHasNoBonus() {
		assertEquals(0.0, b.miningSpeed(1), EPS);
		assertEquals(0.0, b.miningExtraDropChance(1), EPS);
		assertEquals(0.0, b.woodcuttingSpeed(1), EPS);
		assertEquals(0.0, b.woodcuttingExtraDropChance(1), EPS);
		assertEquals(0.0, b.farmingExtraYieldChance(1), EPS);
		assertEquals(0.0, b.combatDamage(1), EPS);
		assertEquals(0.0, b.combatEvadeChance(1), EPS);
	}

	@Test
	void midLevelScalesLinearly() {
		double f = 24.0 / 49.0;
		assertEquals(0.5 * f, b.miningSpeed(25), EPS);
		assertEquals(0.3 * f, b.miningExtraDropChance(25), EPS);
		assertEquals(0.5 * f, b.woodcuttingSpeed(25), EPS);
		assertEquals(0.3 * f, b.woodcuttingExtraDropChance(25), EPS);
		assertEquals(0.5 * f, b.farmingExtraYieldChance(25), EPS);
		assertEquals(0.25 * f, b.combatDamage(25), EPS);
		assertEquals(0.15 * f, b.combatEvadeChance(25), EPS);
	}

	@Test
	void maxLevelHitsCaps() {
		assertEquals(0.5, b.miningSpeed(50), EPS);
		assertEquals(0.3, b.miningExtraDropChance(50), EPS);
		assertEquals(0.5, b.woodcuttingSpeed(50), EPS);
		assertEquals(0.3, b.woodcuttingExtraDropChance(50), EPS);
		assertEquals(0.5, b.farmingExtraYieldChance(50), EPS);
		assertEquals(0.25, b.combatDamage(50), EPS);
		assertEquals(0.15, b.combatEvadeChance(50), EPS);
	}
}
