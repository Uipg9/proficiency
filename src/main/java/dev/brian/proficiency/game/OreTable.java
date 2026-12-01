package dev.brian.proficiency.game;

import java.util.Map;

/** Mining xp per vanilla ore, keyed by block id path (pure, unit-tested). Deepslate variants give x1.2, rounded. */
public final class OreTable {
	private static final String DEEPSLATE = "deepslate_";
	private static final int MODDED_BASE = 5;
	private static final Map<String, Integer> BASE = Map.ofEntries(
		Map.entry("coal_ore", 5),
		Map.entry("copper_ore", 6),
		Map.entry("iron_ore", 8),
		Map.entry("redstone_ore", 8),
		Map.entry("lapis_ore", 10),
		Map.entry("nether_quartz_ore", 8),
		Map.entry("nether_gold_ore", 8),
		Map.entry("gold_ore", 12),
		Map.entry("emerald_ore", 20),
		Map.entry("diamond_ore", 25),
		Map.entry("ancient_debris", 40));

	private OreTable() {}

	/** Xp for a vanilla ore path ("deepslate_iron_ore" -> 10), or 0 if it is not a known ore. */
	public static int xp(String path) {
		Integer base = BASE.get(path);
		if (base != null) {
			return base;
		}
		if (path.startsWith(DEEPSLATE)) {
			Integer shallow = BASE.get(path.substring(DEEPSLATE.length()));
			if (shallow != null) {
				return deepslate(shallow);
			}
		}
		return 0;
	}

	/** Xp for an ore that is only known through #c:ores (other mods). */
	public static int moddedXp(boolean deepslate) {
		return deepslate ? deepslate(MODDED_BASE) : MODDED_BASE;
	}

	private static int deepslate(int base) {
		return (int) Math.round(base * 1.2);
	}
}
