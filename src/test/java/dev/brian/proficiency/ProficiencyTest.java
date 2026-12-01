package dev.brian.proficiency;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ProficiencyTest {
	@Test
	void idUsesModNamespace() {
		var id = Proficiency.id("example");
		assertEquals(Proficiency.MOD_ID, id.getNamespace());
		assertEquals("example", id.getPath());
	}

	@Test
	void langKeyFollowsMinecraftConvention() {
		assertEquals("item.proficiency.example", Proficiency.langKey("item", "example"));
	}
}
