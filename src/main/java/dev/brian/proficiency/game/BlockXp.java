package dev.brian.proficiency.game;

import dev.brian.proficiency.core.Skill;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Decides which skill (and how much xp) breaking a block state with a tool gives. Uses only the state, never the world. */
public final class BlockXp {
	/** Conventional ore tag, so ores from other mods count too (base 5 xp). */
	public static final TagKey<Block> C_ORES = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores"));

	/**
	 * Xp reward (decimal for plain stone-type blocks, e.g. 0.1 for stone);
	 * {@code bonus} says whether the skill's extra-drop bonus may roll (ores, logs, crops; not stone).
	 */
	public record Reward(Skill skill, double xp, boolean bonus) {
		static Reward full(Skill skill, int xp) {
			return new Reward(skill, xp, true);
		}
	}

	private BlockXp() {}

	public static Optional<Reward> classify(BlockState state, ItemStack tool) {
		int ore = oreXp(state);
		if (ore > 0) {
			if (!tool.isCorrectToolForDrops(state) || hasSilkTouch(tool)) {
				return Optional.empty();
			}
			return Optional.of(Reward.full(Skill.MINING, ore));
		}
		if (state.is(BlockTags.LOGS)) {
			return tool.is(ItemTags.AXES) ? Optional.of(Reward.full(Skill.WOODCUTTING, 3)) : Optional.empty();
		}
		int crop = cropXp(state);
		if (crop > 0) {
			return Optional.of(Reward.full(Skill.FARMING, crop));
		}
		if (isPickaxeBlock(state) && tool.is(ItemTags.PICKAXES)
				&& (!state.requiresCorrectToolForDrops() || tool.isCorrectToolForDrops(state))) {
			double xp = GameMath.stoneXp(state.getBlock().defaultDestroyTime());
			return xp > 0 ? Optional.of(new Reward(Skill.MINING, xp, false)) : Optional.empty();
		}
		return Optional.empty();
	}

	/** Valuable blocks (ores, logs, melons...) are always tracked; plain pickaxe blocks only up to a per-chunk cap. */
	public static boolean isValuable(BlockState state) {
		return oreXp(state) > 0 || state.is(BlockTags.LOGS)
			|| state.is(Blocks.MELON) || state.is(Blocks.PUMPKIN) || state.is(Blocks.TORCHFLOWER);
	}

	/** Blocks whose player-placed positions are tracked (they would otherwise be farmable or dupeable). */
	public static boolean isTrackable(BlockState state) {
		return oreXp(state) > 0 || state.is(BlockTags.LOGS) || isPickaxeBlock(state)
			|| state.is(Blocks.MELON) || state.is(Blocks.PUMPKIN) || state.is(Blocks.TORCHFLOWER);
	}

	private static boolean isPickaxeBlock(BlockState state) {
		return state.is(BlockTags.MINEABLE_WITH_PICKAXE);
	}

	private static int oreXp(BlockState state) {
		Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		if (Identifier.DEFAULT_NAMESPACE.equals(id.getNamespace())) {
			int xp = OreTable.xp(id.getPath());
			if (xp > 0) {
				return xp;
			}
		}
		return state.is(C_ORES) ? OreTable.moddedXp(id.getPath().contains("deepslate")) : 0;
	}

	private static int cropXp(BlockState state) {
		Block block = state.getBlock();
		if (block instanceof CropBlock crop) {
			if (!crop.isMaxAge(state)) {
				return 0;
			}
			if (state.is(Blocks.BEETROOTS)) {
				return 5;
			}
			return 4; // wheat, carrots, potatoes, other mature CropBlocks
		}
		if (block instanceof NetherWartBlock) {
			return state.getValue(NetherWartBlock.AGE) >= NetherWartBlock.MAX_AGE ? 5 : 0;
		}
		if (block instanceof CocoaBlock) {
			return state.getValue(CocoaBlock.AGE) >= CocoaBlock.MAX_AGE ? 5 : 0;
		}
		if (block instanceof PitcherCropBlock) {
			return state.getValue(PitcherCropBlock.AGE) >= PitcherCropBlock.MAX_AGE ? 6 : 0;
		}
		// A torchflower crop turns into the torchflower block when grown, so the flower is the "mature" stage.
		// Placed torchflowers are tracked by isTrackable, so placing and breaking one gives nothing.
		if (state.is(Blocks.TORCHFLOWER)) {
			return 6;
		}
		if (state.is(Blocks.MELON) || state.is(Blocks.PUMPKIN)) {
			return 3;
		}
		return 0;
	}

	private static boolean hasSilkTouch(ItemStack tool) {
		return tool.getEnchantments().keySet().stream().anyMatch(h -> h.is(Enchantments.SILK_TOUCH));
	}
}
