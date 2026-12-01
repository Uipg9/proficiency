package dev.brian.proficiency.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class SkillProgressTest {
	private final XpCurve curve = new XpCurve(50, 0.1);

	@Test
	void emptyHasAllSkillsAtZero() {
		SkillProgress p = SkillProgress.empty();
		for (Skill s : Skill.values()) {
			assertEquals(0, p.xp(s));
		}
		assertEquals(Skill.values().length, p.asMap().size());
	}

	@Test
	void ofFillsMissingSkills() {
		SkillProgress p = SkillProgress.of(Map.of(Skill.MINING, 50L));
		assertEquals(50, p.xp(Skill.MINING));
		assertEquals(0, p.xp(Skill.COMBAT));
		assertEquals(Skill.values().length, p.asMap().size());
	}

	@Test
	void asMapIsUnmodifiable() {
		assertThrows(UnsupportedOperationException.class,
			() -> SkillProgress.empty().asMap().put(Skill.MINING, 1L));
	}

	@Test
	void addIsImmutableAndReportsResult() {
		SkillProgress p = SkillProgress.empty();
		SkillProgress.Result r = p.add(Skill.FARMING, 5, curve);
		assertEquals(0, p.xp(Skill.FARMING));
		assertEquals(5, r.progress().xp(Skill.FARMING));
		assertEquals(1, r.oldLevel());
		assertEquals(1, r.newLevel());
		assertEquals(5, r.gained());
		assertFalse(r.leveledUp());
	}

	@Test
	void multiLevelJump() {
		SkillProgress.Result r = SkillProgress.empty().add(Skill.MINING, curve.xpForLevel(10), curve);
		assertEquals(1, r.oldLevel());
		assertEquals(10, r.newLevel());
		assertTrue(r.leveledUp());
	}

	@Test
	void addClampsAtMax() {
		SkillProgress p = SkillProgress.empty().withXp(Skill.COMBAT, curve.maxXp() - 3, curve);
		SkillProgress.Result r = p.add(Skill.COMBAT, 100, curve);
		assertEquals(curve.maxXp(), r.progress().xp(Skill.COMBAT));
		assertEquals(3, r.gained());
		assertEquals(50, r.newLevel());

		SkillProgress.Result again = r.progress().add(Skill.COMBAT, 100, curve);
		assertEquals(0, again.gained());
		assertFalse(again.leveledUp());
	}

	@Test
	void addZeroIsAllowed() {
		assertEquals(0, SkillProgress.empty().add(Skill.MINING, 0, curve).gained());
	}

	@Test
	void negativeAddThrows() {
		assertThrows(IllegalArgumentException.class,
			() -> SkillProgress.empty().add(Skill.MINING, -1, curve));
	}

	@Test
	void withXpClamps() {
		SkillProgress p = SkillProgress.empty();
		assertEquals(0, p.withXp(Skill.MINING, -10, curve).xp(Skill.MINING));
		assertEquals(curve.maxXp(), p.withXp(Skill.MINING, Long.MAX_VALUE, curve).xp(Skill.MINING));
		assertEquals(42, p.withXp(Skill.MINING, 42, curve).xp(Skill.MINING));
	}
}
