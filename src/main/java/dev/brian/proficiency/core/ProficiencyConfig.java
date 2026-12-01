package dev.brian.proficiency.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Settings from config/proficiency.json. Caps are fractions (0.5 = +50%). Per-skill xp multipliers
 * are multiplied with the global {@code xpMultiplier}.
 */
public record ProficiencyConfig(int maxLevel, double xpScale, double xpMultiplier,
		double miningSpeedCap, double miningDropCap, double woodcuttingSpeedCap, double woodcuttingDropCap,
		double farmingYieldCap, double combatDamageCap, double combatEvadeCap,
		double miningXp, double woodcuttingXp, double farmingXp, double combatXp) {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final double MIN_XP_SCALE = 0.01;
	private static final ProficiencyConfig DEFAULTS =
		new ProficiencyConfig(50, 0.1, 1.0, 0.5, 0.3, 0.5, 0.3, 0.5, 0.25, 0.15, 1.0, 1.0, 1.0, 1.0);

	public static ProficiencyConfig defaults() {
		return DEFAULTS;
	}

	/** Missing keys use defaults; out-of-range values are clamped. Malformed JSON -> IllegalArgumentException. */
	public static ProficiencyConfig parse(String json) {
		if (json == null) {
			throw new IllegalArgumentException("config json is null");
		}
		try {
			JsonElement root = JsonParser.parseString(json);
			if (!root.isJsonObject()) {
				throw new IllegalArgumentException("config root must be a JSON object");
			}
			JsonObject o = root.getAsJsonObject();
			ProficiencyConfig d = DEFAULTS;
			return new ProficiencyConfig(
				(int) Math.round(num(o, "maxLevel", d.maxLevel, 2, 99)),
				num(o, "xpScale", d.xpScale, MIN_XP_SCALE, 10),
				num(o, "xpMultiplier", d.xpMultiplier, 0, 100),
				num(o, "miningSpeedCap", d.miningSpeedCap, 0, 10),
				num(o, "miningDropCap", d.miningDropCap, 0, 1),
				num(o, "woodcuttingSpeedCap", d.woodcuttingSpeedCap, 0, 10),
				num(o, "woodcuttingDropCap", d.woodcuttingDropCap, 0, 1),
				num(o, "farmingYieldCap", d.farmingYieldCap, 0, 1),
				num(o, "combatDamageCap", d.combatDamageCap, 0, 10),
				num(o, "combatEvadeCap", d.combatEvadeCap, 0, 1),
				num(o, "miningXp", d.miningXp, 0, 100),
				num(o, "woodcuttingXp", d.woodcuttingXp, 0, 100),
				num(o, "farmingXp", d.farmingXp, 0, 100),
				num(o, "combatXp", d.combatXp, 0, 100));
		} catch (IllegalArgumentException e) {
			throw e;
		} catch (RuntimeException e) {
			throw new IllegalArgumentException("malformed config: " + e.getMessage(), e);
		}
	}

	private static double num(JsonObject o, String key, double fallback, double min, double max) {
		JsonElement e = o.get(key);
		if (e == null || e.isJsonNull()) {
			return fallback;
		}
		if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isNumber()) {
			throw new IllegalArgumentException("config key '" + key + "' must be a number");
		}
		double v = e.getAsDouble();
		if (Double.isNaN(v)) {
			return fallback;
		}
		return Math.clamp(v, min, max);
	}

	public String toJson() {
		JsonObject o = new JsonObject();
		o.addProperty("maxLevel", maxLevel);
		o.addProperty("xpScale", xpScale);
		o.addProperty("xpMultiplier", xpMultiplier);
		o.addProperty("miningSpeedCap", miningSpeedCap);
		o.addProperty("miningDropCap", miningDropCap);
		o.addProperty("woodcuttingSpeedCap", woodcuttingSpeedCap);
		o.addProperty("woodcuttingDropCap", woodcuttingDropCap);
		o.addProperty("farmingYieldCap", farmingYieldCap);
		o.addProperty("combatDamageCap", combatDamageCap);
		o.addProperty("combatEvadeCap", combatEvadeCap);
		o.addProperty("miningXp", miningXp);
		o.addProperty("woodcuttingXp", woodcuttingXp);
		o.addProperty("farmingXp", farmingXp);
		o.addProperty("combatXp", combatXp);
		return GSON.toJson(o);
	}

	/** Per-skill multiplier times the global {@code xpMultiplier}. */
	public double xpMultiplier(Skill s) {
		double perSkill = switch (s) {
			case MINING -> miningXp;
			case WOODCUTTING -> woodcuttingXp;
			case FARMING -> farmingXp;
			case COMBAT -> combatXp;
		};
		return perSkill * xpMultiplier;
	}

	public XpCurve curve() {
		return new XpCurve(maxLevel, xpScale);
	}
}
