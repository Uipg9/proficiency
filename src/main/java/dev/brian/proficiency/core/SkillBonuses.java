package dev.brian.proficiency.core;

/** Linear bonuses: each bonus = fraction(level) * cap. Values are fractions (0.5 = +50%). */
public final class SkillBonuses {
	private final ProficiencyConfig config;

	public SkillBonuses(ProficiencyConfig config) {
		this.config = config;
	}

	/** (level - 1) / (maxLevel - 1), clamped to [0, 1]. */
	public double fraction(int level) {
		double f = (double) (level - 1) / (config.maxLevel() - 1);
		return Math.clamp(f, 0.0, 1.0);
	}

	public double miningSpeed(int level) {
		return fraction(level) * config.miningSpeedCap();
	}

	public double miningExtraDropChance(int level) {
		return fraction(level) * config.miningDropCap();
	}

	public double woodcuttingSpeed(int level) {
		return fraction(level) * config.woodcuttingSpeedCap();
	}

	public double woodcuttingExtraDropChance(int level) {
		return fraction(level) * config.woodcuttingDropCap();
	}

	public double farmingExtraYieldChance(int level) {
		return fraction(level) * config.farmingYieldCap();
	}

	public double combatDamage(int level) {
		return fraction(level) * config.combatDamageCap();
	}

	public double combatEvadeChance(int level) {
		return fraction(level) * config.combatEvadeCap();
	}
}
