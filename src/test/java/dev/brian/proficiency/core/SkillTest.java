package dev.brian.proficiency.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class SkillTest {
	@Test
	void idAndDisplayName() {
		assertEquals("mining", Skill.MINING.id());
		assertEquals("Mining", Skill.MINING.displayName());
		assertEquals("woodcutting", Skill.WOODCUTTING.id());
		assertEquals("Woodcutting", Skill.WOODCUTTING.displayName());
	}

	@Test
	void byIdRoundTripsEverySkill() {
		for (Skill s : Skill.values()) {
			assertEquals(Optional.of(s), Skill.byId(s.id()));
		}
	}

	@Test
	void byIdUnknownOrNullIsEmpty() {
		assertTrue(Skill.byId("fishing").isEmpty());
		assertTrue(Skill.byId(null).isEmpty());
		assertEquals(Optional.of(Skill.COMBAT), Skill.byId("COMBAT"));
	}
}
