package dev.brian.proficiency.core;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/** Immutable per-skill total xp. */
public final class SkillProgress {
	private static final SkillProgress EMPTY = new SkillProgress(new EnumMap<>(Skill.class));

	private final Map<Skill, Long> xp;

	private SkillProgress(EnumMap<Skill, Long> xp) {
		for (Skill s : Skill.values()) {
			xp.putIfAbsent(s, 0L);
		}
		this.xp = Collections.unmodifiableMap(xp);
	}

	public static SkillProgress empty() {
		return EMPTY;
	}

	/** Missing skills start at 0; null values are treated as 0. */
	public static SkillProgress of(Map<Skill, Long> xp) {
		EnumMap<Skill, Long> copy = new EnumMap<>(Skill.class);
		xp.forEach((s, v) -> {
			if (s != null) {
				copy.put(s, v == null ? 0L : Math.max(0L, v));
			}
		});
		return new SkillProgress(copy);
	}

	public long xp(Skill s) {
		return xp.get(s);
	}

	public Map<Skill, Long> asMap() {
		return Collections.unmodifiableMap(new EnumMap<>(xp));
	}

	public Result add(Skill s, long amount, XpCurve curve) {
		if (amount < 0) {
			throw new IllegalArgumentException("amount must be >= 0: " + amount);
		}
		long old = xp(s);
		long max = curve.maxXp();
		// Overflow-safe: compare against remaining room instead of computing old + amount first.
		long next = amount >= max - old ? max : old + amount;
		SkillProgress progress = withXp(s, next, curve);
		return new Result(progress, curve.levelFor(old), curve.levelFor(next), Math.max(0, next - old));
	}

	public SkillProgress withXp(Skill s, long value, XpCurve curve) {
		EnumMap<Skill, Long> copy = new EnumMap<>(xp);
		copy.put(s, Math.clamp(value, 0L, curve.maxXp()));
		return new SkillProgress(copy);
	}

	public record Result(SkillProgress progress, int oldLevel, int newLevel, long gained) {
		public boolean leveledUp() {
			return newLevel > oldLevel;
		}
	}
}
