package dev.brian.proficiency.core;

/**
 * OSRS experience curve scaled by {@code xpScale}:
 * {@code xpForLevel(L) = round(floor(sum_{l=1}^{L-1} floor(l + 300 * 2^(l/7)) / 4) * xpScale)}.
 */
public final class XpCurve {
	private final int maxLevel;
	/** table[level] = total xp needed to reach that level; index 0 unused. */
	private final long[] table;

	public XpCurve(int maxLevel, double xpScale) {
		if (maxLevel < 2) {
			throw new IllegalArgumentException("maxLevel must be >= 2: " + maxLevel);
		}
		if (!(xpScale > 0) || Double.isInfinite(xpScale)) {
			throw new IllegalArgumentException("xpScale must be > 0: " + xpScale);
		}
		this.maxLevel = maxLevel;
		this.table = new long[maxLevel + 1];
		double points = 0;
		for (int level = 2; level <= maxLevel; level++) {
			int l = level - 1;
			points += Math.floor(l + 300.0 * Math.pow(2.0, l / 7.0));
			long osrs = (long) Math.floor(points / 4.0);
			// Keep the table strictly increasing even for tiny scales where rounding could collide.
			table[level] = Math.max(Math.round(osrs * xpScale), table[level - 1] + 1);
		}
	}

	public int maxLevel() {
		return maxLevel;
	}

	/** Total xp to reach {@code level}; level is clamped to [1, maxLevel]. */
	public long xpForLevel(int level) {
		return table[Math.clamp(level, 1, maxLevel)];
	}

	public long maxXp() {
		return table[maxLevel];
	}

	public int levelFor(long xp) {
		int level = 1;
		while (level < maxLevel && xp >= table[level + 1]) {
			level++;
		}
		return level;
	}

	public double progressToNext(long xp) {
		int level = levelFor(xp);
		if (level >= maxLevel) {
			return 1.0;
		}
		long start = table[level];
		long span = table[level + 1] - start;
		return Math.clamp((double) (Math.max(xp, 0) - start) / span, 0.0, 1.0);
	}

	public long xpToNext(long xp) {
		int level = levelFor(xp);
		if (level >= maxLevel) {
			return 0;
		}
		return table[level + 1] - Math.max(xp, 0);
	}
}
