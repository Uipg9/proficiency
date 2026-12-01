package dev.brian.proficiency.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ProficiencyConfigTest {
	@Test
	void defaults() {
		ProficiencyConfig c = ProficiencyConfig.defaults();
		assertEquals(new ProficiencyConfig(50, 0.1, 1.0, 0.5, 0.3, 0.5, 0.3, 0.5, 0.25, 0.15,
			1.0, 1.0, 1.0, 1.0), c);
		for (Skill s : Skill.values()) {
			assertEquals(1.0, c.xpMultiplier(s));
		}
		assertEquals(50, c.curve().maxLevel());
		assertEquals(10133, c.curve().maxXp());
	}

	@Test
	void emptyObjectGivesDefaults() {
		assertEquals(ProficiencyConfig.defaults(), ProficiencyConfig.parse("{}"));
	}

	@Test
	void missingKeysFallBackToDefaults() {
		ProficiencyConfig c = ProficiencyConfig.parse("{\"maxLevel\": 30, \"combatDamageCap\": 1.0}");
		assertEquals(30, c.maxLevel());
		assertEquals(1.0, c.combatDamageCap());
		assertEquals(0.1, c.xpScale());
		assertEquals(0.15, c.combatEvadeCap());
	}

	@Test
	void clamping() {
		ProficiencyConfig c = ProficiencyConfig.parse("""
			{"maxLevel": 500, "xpScale": 50, "xpMultiplier": -3,
			 "miningSpeedCap": 99, "miningDropCap": 2, "woodcuttingSpeedCap": -1,
			 "woodcuttingDropCap": -0.5, "farmingYieldCap": 1.5, "combatDamageCap": 11,
			 "combatEvadeCap": 3, "miningXp": 500, "woodcuttingXp": -2}
			""");
		assertEquals(100.0, c.miningXp());
		assertEquals(0.0, c.woodcuttingXp());
		assertEquals(1.0, c.farmingXp());
		assertEquals(99, c.maxLevel());
		assertEquals(10.0, c.xpScale());
		assertEquals(0.0, c.xpMultiplier());
		assertEquals(10.0, c.miningSpeedCap());
		assertEquals(1.0, c.miningDropCap());
		assertEquals(0.0, c.woodcuttingSpeedCap());
		assertEquals(0.0, c.woodcuttingDropCap());
		assertEquals(1.0, c.farmingYieldCap());
		assertEquals(10.0, c.combatDamageCap());
		assertEquals(1.0, c.combatEvadeCap());

		ProficiencyConfig low = ProficiencyConfig.parse("{\"maxLevel\": 0, \"xpScale\": 0, \"xpMultiplier\": 1000}");
		assertEquals(2, low.maxLevel());
		assertEquals(100.0, low.xpMultiplier());
		assertTrue(low.xpScale() > 0.0);
	}

	@Test
	void malformedThrows() {
		assertThrows(IllegalArgumentException.class, () -> ProficiencyConfig.parse("{not json"));
		assertThrows(IllegalArgumentException.class, () -> ProficiencyConfig.parse("[1,2]"));
		assertThrows(IllegalArgumentException.class, () -> ProficiencyConfig.parse("{\"maxLevel\": \"lots\"}"));
		assertThrows(IllegalArgumentException.class, () -> ProficiencyConfig.parse(""));
		assertThrows(IllegalArgumentException.class, () -> ProficiencyConfig.parse(null));
	}

	@Test
	void perSkillXpMultiplierTimesGlobal() {
		ProficiencyConfig c = ProficiencyConfig.parse(
			"{\"xpMultiplier\": 2.0, \"miningXp\": 1.5, \"woodcuttingXp\": 0.5, \"farmingXp\": 0, \"combatXp\": 3}");
		assertEquals(3.0, c.xpMultiplier(Skill.MINING), 1e-9);
		assertEquals(1.0, c.xpMultiplier(Skill.WOODCUTTING), 1e-9);
		assertEquals(0.0, c.xpMultiplier(Skill.FARMING), 1e-9);
		assertEquals(6.0, c.xpMultiplier(Skill.COMBAT), 1e-9);
	}

	@Test
	void roundTrip() {
		ProficiencyConfig c = new ProficiencyConfig(70, 0.25, 2.0, 1.0, 0.4, 0.6, 0.2, 0.7, 0.5, 0.1,
			1.5, 0.5, 2.0, 0.0);
		assertEquals(c, ProficiencyConfig.parse(c.toJson()));
		assertEquals(ProficiencyConfig.defaults(), ProficiencyConfig.parse(ProficiencyConfig.defaults().toJson()));
	}
}
