package dev.brian.proficiency.gui;

import java.util.Locale;

/** Pure text for the /skills menu lore (no Minecraft imports, unit-tested). */
public final class SkillsText {
	/** Number of segments in the text progress bar. */
	public static final int BAR_WIDTH = 20;
	public static final String BAR_CHAR = "|";

	private SkillsText() {}

	/** 1234 -> "1,234" (comma grouping, independent of the system locale). */
	public static String formatNumber(long n) {
		return String.format(Locale.ROOT, "%,d", n);
	}

	public static String levelLine(int level, int maxLevel) {
		return "Level " + level + " / " + maxLevel;
	}

	public static String xpLine(long xp) {
		return "XP " + formatNumber(xp);
	}

	public static String nextLine(long xpToNext, boolean maxed) {
		return maxed ? "Max level reached" : "Next level in " + formatNumber(xpToNext) + " XP";
	}

	public static String totalLine(int total, int max) {
		return "Total level: " + total + " / " + max;
	}

	/** How many of {@code width} segments are filled for a progress in [0, 1] (floored, clamped, NaN = 0). */
	public static int filledSegments(double progress, int width) {
		if (!(progress > 0)) return 0;
		if (progress >= 1) return width;
		return Math.min(width, (int) Math.floor(progress * width + 1e-9));
	}

	/** Floored percentage, e.g. 0.4399 -> "43%". */
	public static String percent(double progress) {
		return filledSegments(progress, 100) + "%";
	}

	public static String barFilled(double progress) {
		return BAR_CHAR.repeat(filledSegments(progress, BAR_WIDTH));
	}

	public static String barEmpty(double progress) {
		return BAR_CHAR.repeat(BAR_WIDTH - filledSegments(progress, BAR_WIDTH));
	}
}
