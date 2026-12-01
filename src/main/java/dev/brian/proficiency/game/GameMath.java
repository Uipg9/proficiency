package dev.brian.proficiency.game;

/** Pure number rules for the game layer (no Minecraft imports, unit-tested). */
public final class GameMath {
	private static final double EPS = 1e-9;

	private GameMath() {}

	/**
	 * Decimal Mining xp for a non-ore pickaxe block: hardness / 15, clamped to [0.05, 1], rounded to 0.01.
	 * Stone (1.5) 0.1, deepslate (3) 0.2, netherrack 0.05, obsidian 1.0. Unbreakable blocks (negative hardness) 0.
	 */
	public static double stoneXp(float hardness) {
		if (hardness < 0) {
			return 0.0;
		}
		double xp = Math.max(0.05, Math.min(1.0, hardness / 15.0));
		return Math.round(xp * 100.0) / 100.0;
	}

	/** Whole xp and leftover fraction after adding {@code add} to a stored fraction. */
	public record Split(long whole, double remainder) {}

	public static Split split(double partial, double add) {
		double total = Math.max(0, partial) + Math.max(0, add);
		long whole = (long) Math.floor(total + 1e-9);
		double rem = Math.max(0, total - whole);
		rem = Math.round(rem * 1e6) / 1e6; // keep binary noise from piling up
		return new Split(whole, rem);
	}

	/**
	 * Base xp times the config multiplier, rounded. A positive base keeps at least 1 xp,
	 * unless the multiplier is 0 (that disables the skill's xp).
	 */
	public static long applyMultiplier(long base, double multiplier) {
		if (base <= 0 || !(multiplier > 0)) {
			return 0;
		}
		return Math.max(1, Math.round(base * multiplier));
	}

	/** Combat xp: damage dealt capped at the target's health before the hit, rounded, at least 1. */
	public static long combatXp(float damageTaken, float healthBefore) {
		if (!(damageTaken > 0) || !(healthBefore > 0)) {
			return 0;
		}
		return Math.max(1, Math.round(Math.min(damageTaken, healthBefore)));
	}

	public enum ModifierAction { NONE, REMOVE, SET }

	/** What to do with a transient modifier so it ends up at {@code wanted} (0 = absent) with as few updates as possible. */
	public static ModifierAction modifierAction(boolean present, double currentAmount, double wanted) {
		if (Math.abs(wanted) < EPS) {
			return present ? ModifierAction.REMOVE : ModifierAction.NONE;
		}
		if (present && Math.abs(currentAmount - wanted) < EPS) {
			return ModifierAction.NONE;
		}
		return ModifierAction.SET;
	}
}
