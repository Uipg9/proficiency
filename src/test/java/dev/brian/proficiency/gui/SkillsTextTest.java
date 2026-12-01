package dev.brian.proficiency.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SkillsTextTest {
	@Test
	void formatsNumbersWithThousandsSeparators() {
		assertEquals("0", SkillsText.formatNumber(0));
		assertEquals("999", SkillsText.formatNumber(999));
		assertEquals("1,234", SkillsText.formatNumber(1234));
		assertEquals("10,133", SkillsText.formatNumber(10133));
		assertEquals("1,000,000", SkillsText.formatNumber(1_000_000));
	}

	@Test
	void loreLines() {
		assertEquals("Level 12 / 50", SkillsText.levelLine(12, 50));
		assertEquals("XP 1,234", SkillsText.xpLine(1234));
		assertEquals("Next level in 210 XP", SkillsText.nextLine(210, false));
		assertEquals("Next level in 1,500 XP", SkillsText.nextLine(1500, false));
		assertEquals("Max level reached", SkillsText.nextLine(0, true));
		assertEquals("Total level: 4 / 200", SkillsText.totalLine(4, 200));
	}

	@Test
	void filledSegmentsFloorsAndClamps() {
		assertEquals(0, SkillsText.filledSegments(0.0, 20));
		assertEquals(0, SkillsText.filledSegments(0.049, 20));
		assertEquals(1, SkillsText.filledSegments(0.05, 20));
		assertEquals(10, SkillsText.filledSegments(0.5, 20));
		assertEquals(19, SkillsText.filledSegments(0.999, 20));
		assertEquals(20, SkillsText.filledSegments(1.0, 20));
		assertEquals(20, SkillsText.filledSegments(5.0, 20));
		assertEquals(0, SkillsText.filledSegments(-1.0, 20));
		assertEquals(0, SkillsText.filledSegments(Double.NaN, 20));
	}

	@Test
	void percentFloors() {
		assertEquals("0%", SkillsText.percent(0.0));
		assertEquals("43%", SkillsText.percent(0.4399));
		assertEquals("99%", SkillsText.percent(0.999));
		assertEquals("100%", SkillsText.percent(1.0));
		assertEquals("100%", SkillsText.percent(2.0));
		assertEquals("0%", SkillsText.percent(Double.NaN));
	}

	@Test
	void barStringsSplitTheWidth() {
		assertEquals("||||||||||", SkillsText.barFilled(0.5));
		assertEquals("||||||||||", SkillsText.barEmpty(0.5));
		assertEquals(SkillsText.BAR_WIDTH, SkillsText.barFilled(1.0).length());
		assertEquals("", SkillsText.barEmpty(1.0));
		assertEquals("", SkillsText.barFilled(0.0));
	}
}
