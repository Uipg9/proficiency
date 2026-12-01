package dev.brian.proficiency.core;

import java.util.Locale;
import java.util.Optional;

public enum Skill {
	MINING("Mining"),
	WOODCUTTING("Woodcutting"),
	FARMING("Farming"),
	COMBAT("Combat");

	private final String id;
	private final String displayName;

	Skill(String displayName) {
		this.id = name().toLowerCase(Locale.ROOT);
		this.displayName = displayName;
	}

	public String id() {
		return id;
	}

	public String displayName() {
		return displayName;
	}

	/** Case-insensitive lookup; empty for null or unknown ids. */
	public static Optional<Skill> byId(String id) {
		if (id == null) {
			return Optional.empty();
		}
		String key = id.toLowerCase(Locale.ROOT);
		for (Skill s : values()) {
			if (s.id.equals(key)) {
				return Optional.of(s);
			}
		}
		return Optional.empty();
	}
}
