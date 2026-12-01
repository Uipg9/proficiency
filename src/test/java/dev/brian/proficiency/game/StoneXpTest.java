package dev.brian.proficiency.game;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class StoneXpTest {
	@Test
	void decimalXpScalesWithHardness() {
		assertEquals(0.1, GameMath.stoneXp(1.5f), 1e-9);  // stone, granite, andesite
		assertEquals(0.2, GameMath.stoneXp(3.0f), 1e-9);  // deepslate, end stone
		assertEquals(0.13, GameMath.stoneXp(2.0f), 1e-9); // cobblestone, rounded to 0.01
	}

	@Test
	void decimalXpIsClamped() {
		assertEquals(0.05, GameMath.stoneXp(0.4f), 1e-9); // netherrack floor
		assertEquals(1.0, GameMath.stoneXp(50f), 1e-9);   // obsidian cap
		assertEquals(0.0, GameMath.stoneXp(-1f), 1e-9);   // unbreakable: never
	}

	@Test
	void fractionsCarryOver() {
		GameMath.Split s = GameMath.split(0.0, 0.1);
		assertEquals(0, s.whole());
		assertEquals(0.1, s.remainder(), 1e-9);
		double partial = 0.0;
		long whole = 0;
		for (int i = 0; i < 10; i++) { // ten stone blocks = exactly one xp, despite 0.1 not being exact in binary
			GameMath.Split step = GameMath.split(partial, 0.1);
			whole += step.whole();
			partial = step.remainder();
		}
		assertEquals(1, whole);
		assertEquals(0.0, partial, 1e-6);
		GameMath.Split big = GameMath.split(0.75, 8.5);
		assertEquals(9, big.whole());
		assertEquals(0.25, big.remainder(), 1e-9);
	}

	@Test
	void popupShowsDecimals() {
		assertEquals("+0.1 Mining XP  |  Lv 3 (12%)", GameText.popup(dev.brian.proficiency.core.Skill.MINING, 0.1, 3, 0.12, false));
		assertEquals("+1.25 Mining XP  |  Lv 3 (12%)", GameText.popup(dev.brian.proficiency.core.Skill.MINING, 1.25, 3, 0.12, false));
		assertEquals("+8 Mining XP  |  Lv 3 (12%)", GameText.popup(dev.brian.proficiency.core.Skill.MINING, 8.0, 3, 0.12, false));
	}
}
