package dev.brian.proficiency.game;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.brian.proficiency.core.Skill;
import dev.brian.proficiency.core.SkillProgress;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/** Immutable per-player skill data stored in the {@code proficiency:skills} attachment. Replace it on change. */
public record SkillData(Map<Skill, Long> xp, boolean popups, Map<Skill, Double> partial) {
	public static final SkillData EMPTY = new SkillData(Map.of(), true, Map.of());

	/** Skill ids as keys so unknown ids (removed skills) are dropped instead of failing the whole load. */
	private static final Codec<Map<Skill, Long>> XP_CODEC = Codec.unboundedMap(Codec.STRING, Codec.LONG).xmap(
		raw -> {
			EnumMap<Skill, Long> out = new EnumMap<>(Skill.class);
			raw.forEach((id, v) -> Skill.byId(id).ifPresent(s -> out.put(s, Math.max(0L, v))));
			return Map.copyOf(out);
		},
		map -> {
			Map<String, Long> out = new HashMap<>();
			map.forEach((s, v) -> out.put(s.id(), v));
			return out;
		});

	private static final Codec<Map<Skill, Double>> PARTIAL_CODEC = Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).xmap(
		raw -> {
			EnumMap<Skill, Double> out = new EnumMap<>(Skill.class);
			raw.forEach((id, v) -> Skill.byId(id).ifPresent(s -> {
				if (v > 0 && v < 1) {
					out.put(s, v);
				}
			}));
			return Map.copyOf(out);
		},
		map -> {
			Map<String, Double> out = new HashMap<>();
			map.forEach((s, v) -> out.put(s.id(), v));
			return out;
		});

	public static final Codec<SkillData> CODEC = RecordCodecBuilder.create(i -> i.group(
		XP_CODEC.optionalFieldOf("xp", Map.of()).forGetter(SkillData::xp),
		Codec.BOOL.optionalFieldOf("popups", true).forGetter(SkillData::popups),
		PARTIAL_CODEC.optionalFieldOf("partial", Map.of()).forGetter(SkillData::partial)
	).apply(i, SkillData::new));

	public SkillData {
		xp = Map.copyOf(xp);
		partial = Map.copyOf(partial);
	}

	/** Fraction of an xp point stored for a skill (decimal xp from stone-type blocks), 0..1. */
	public double partial(Skill s) {
		return partial.getOrDefault(s, 0.0);
	}

	public SkillData withPartial(Skill s, double value) {
		EnumMap<Skill, Double> next = new EnumMap<>(Skill.class);
		next.putAll(partial);
		if (value > 0) {
			next.put(s, value);
		} else {
			next.remove(s);
		}
		return new SkillData(xp, popups, next);
	}

	public SkillProgress progress() {
		return SkillProgress.of(xp);
	}

	public SkillData withProgress(SkillProgress progress) {
		return new SkillData(progress.asMap(), popups, partial);
	}

	public SkillData withPopups(boolean on) {
		return new SkillData(xp, on, partial);
	}
}
