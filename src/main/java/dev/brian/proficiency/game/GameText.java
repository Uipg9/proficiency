package dev.brian.proficiency.game;

import dev.brian.proficiency.core.Skill;
import dev.brian.proficiency.core.SkillBonuses;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Pure text for popups, level-up lines and bonus descriptions (no Minecraft imports, unit-tested). */
public final class GameText {
	private GameText() {}

	/** {@code +8 Mining XP  |  Lv 12 (43%)}; at max level the percentage becomes {@code MAX}. */
	public static String popup(Skill skill, double gained, int level, double progress, boolean maxed) {
		return "+" + formatXp(gained) + " " + skill.displayName() + " XP  |  Lv " + level
			+ " (" + (maxed ? "MAX" : floorPercent(progress)) + ")";
	}

	/** 8.0 -> "8", 0.1 -> "0.1", 1.25 -> "1.25" (at most two decimals). */
	public static String formatXp(double xp) {
		double r = Math.round(xp * 100.0) / 100.0;
		if (r == Math.rint(r)) {
			return Long.toString((long) r);
		}
		return java.math.BigDecimal.valueOf(r).stripTrailingZeros().toPlainString();
	}

	/** Floored, clamped percentage: 0.4399 -> "43%". NaN -> "0%". */
	public static String floorPercent(double progress) {
		if (!(progress > 0)) {
			return "0%";
		}
		return Math.min(100, (int) Math.floor(progress * 100 + 1e-9)) + "%";
	}

	public static String levelUp(Skill skill, int level) {
		return skill.displayName() + " is now level " + level + "!";
	}

	public static String maxLevel(Skill skill, int maxLevel) {
		return skill.displayName() + " has reached the max level (" + maxLevel + ")!";
	}

	/** Bonus fraction as a percentage with at most one decimal: 0.2449 -> "24.5%", 0.5 -> "50%". */
	public static String pct(double fraction) {
		BigDecimal d = BigDecimal.valueOf(fraction * 100).setScale(1, RoundingMode.HALF_UP).stripTrailingZeros();
		if (d.signum() == 0) {
			return "0%";
		}
		return d.toPlainString() + "%";
	}

	public static List<String> bonusLines(Skill skill, int level, SkillBonuses b) {
		return switch (skill) {
			case MINING -> List.of(
				"Break speed +" + pct(b.miningSpeed(level)) + " (pickaxe)",
				"Extra ore drop chance " + pct(b.miningExtraDropChance(level)));
			case WOODCUTTING -> List.of(
				"Break speed +" + pct(b.woodcuttingSpeed(level)) + " (axe)",
				"Extra log drop chance " + pct(b.woodcuttingExtraDropChance(level)));
			case FARMING -> List.of(
				"Extra crop yield chance " + pct(b.farmingExtraYieldChance(level)));
			case COMBAT -> List.of(
				"Attack damage +" + pct(b.combatDamage(level)),
				"Evade chance " + pct(b.combatEvadeChance(level)));
		};
	}
}
