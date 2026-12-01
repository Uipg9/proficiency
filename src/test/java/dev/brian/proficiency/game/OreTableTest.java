package dev.brian.proficiency.game;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class OreTableTest {
	@Test
	void baseValues() {
		assertEquals(5, OreTable.xp("coal_ore"));
		assertEquals(6, OreTable.xp("copper_ore"));
		assertEquals(8, OreTable.xp("iron_ore"));
		assertEquals(8, OreTable.xp("redstone_ore"));
		assertEquals(10, OreTable.xp("lapis_ore"));
		assertEquals(8, OreTable.xp("nether_quartz_ore"));
		assertEquals(8, OreTable.xp("nether_gold_ore"));
		assertEquals(12, OreTable.xp("gold_ore"));
		assertEquals(20, OreTable.xp("emerald_ore"));
		assertEquals(25, OreTable.xp("diamond_ore"));
		assertEquals(40, OreTable.xp("ancient_debris"));
	}

	@Test
	void deepslateIsTimesOnePointTwoRounded() {
		assertEquals(6, OreTable.xp("deepslate_coal_ore"));
		assertEquals(7, OreTable.xp("deepslate_copper_ore"));
		assertEquals(10, OreTable.xp("deepslate_iron_ore"));
		assertEquals(14, OreTable.xp("deepslate_gold_ore"));
		assertEquals(30, OreTable.xp("deepslate_diamond_ore"));
	}

	@Test
	void unknownIsZero() {
		assertEquals(0, OreTable.xp("stone"));
		assertEquals(0, OreTable.xp("deepslate"));
		assertEquals(0, OreTable.xp("deepslate_stone"));
	}

	@Test
	void moddedOreFallback() {
		assertEquals(5, OreTable.moddedXp(false));
		assertEquals(6, OreTable.moddedXp(true));
	}
}
