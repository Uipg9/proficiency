package dev.brian.proficiency.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.brian.proficiency.core.Skill;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SkillDataCodecTest {
	@Test
	void roundTripKeepsXpPopupsAndFractions() {
		SkillData data = new SkillData(Map.of(Skill.MINING, 447L, Skill.COMBAT, 12L), false, Map.of(Skill.MINING, 0.3));
		JsonElement json = SkillData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
		SkillData back = SkillData.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
		assertEquals(data, back);
		assertEquals(0.3, back.partial(Skill.MINING), 1e-9);
		assertFalse(back.popups());
	}

	@Test
	void oldSavesWithoutPartialStillLoad() {
		SkillData back = SkillData.CODEC.parse(JsonOps.INSTANCE,
			JsonParser.parseString("{\"xp\":{\"mining\":5}}")).getOrThrow();
		assertEquals(5L, back.xp().get(Skill.MINING));
		assertTrue(back.popups());
		assertEquals(0.0, back.partial(Skill.MINING));
	}

	@Test
	void unknownSkillsAndBadFractionsAreDropped() {
		SkillData back = SkillData.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(
			"{\"xp\":{\"mining\":5,\"fishing\":9},\"partial\":{\"farming\":1.5,\"combat\":0.25}}")).getOrThrow();
		assertEquals(Map.of(Skill.MINING, 5L), back.xp());
		assertEquals(Map.of(Skill.COMBAT, 0.25), back.partial());
	}
}
