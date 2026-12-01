package dev.brian.proficiency.game;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.brian.proficiency.core.ProficiencyConfig;
import dev.brian.proficiency.core.Skill;
import dev.brian.proficiency.core.SkillBonuses;
import java.util.List;
import org.junit.jupiter.api.Test;

class GameTextTest {
	private final SkillBonuses bonuses = new SkillBonuses(ProficiencyConfig.defaults());

	@Test
	void popupFormat() {
		assertEquals("+8 Mining XP  |  Lv 12 (43%)", GameText.popup(Skill.MINING, 8, 12, 0.4399, false));
		assertEquals("+120 Woodcutting XP  |  Lv 3 (0%)", GameText.popup(Skill.WOODCUTTING, 120, 3, 0.0, false));
		assertEquals("+5 Combat XP  |  Lv 50 (MAX)", GameText.popup(Skill.COMBAT, 5, 50, 1.0, true));
	}

	@Test
	void percentFloorsAndClamps() {
		assertEquals("99%", GameText.floorPercent(0.999));
		assertEquals("100%", GameText.floorPercent(1.5));
		assertEquals("0%", GameText.floorPercent(Double.NaN));
	}

	@Test
	void levelUpLines() {
		assertEquals("Mining is now level 13!", GameText.levelUp(Skill.MINING, 13));
		assertEquals("Farming has reached the max level (50)!", GameText.maxLevel(Skill.FARMING, 50));
	}

	@Test
	void bonusPercentFormatting() {
		assertEquals("50%", GameText.pct(0.5));
		assertEquals("24.5%", GameText.pct(0.5 * 24 / 49));
		assertEquals("0.3%", GameText.pct(0.15 / 49));
		assertEquals("0%", GameText.pct(0));
	}

	@Test
	void bonusLinesAtMax() {
		assertEquals(List.of("Break speed +50% (pickaxe)", "Extra ore drop chance 30%"),
			GameText.bonusLines(Skill.MINING, 50, bonuses));
		assertEquals(List.of("Break speed +50% (axe)", "Extra log drop chance 30%"),
			GameText.bonusLines(Skill.WOODCUTTING, 50, bonuses));
		assertEquals(List.of("Extra crop yield chance 50%"),
			GameText.bonusLines(Skill.FARMING, 50, bonuses));
		assertEquals(List.of("Attack damage +25%", "Evade chance 15%"),
			GameText.bonusLines(Skill.COMBAT, 50, bonuses));
	}

	@Test
	void bonusLinesAtLevelOne() {
		assertEquals(List.of("Break speed +0% (pickaxe)", "Extra ore drop chance 0%"),
			GameText.bonusLines(Skill.MINING, 1, bonuses));
	}
}
