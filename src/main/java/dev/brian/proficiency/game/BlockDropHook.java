package dev.brian.proficiency.game;

import dev.brian.proficiency.core.Skill;
import dev.brian.proficiency.core.SkillBonuses;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Called from {@code Block.dropResources(state, level, pos, blockEntity, entity, tool)}, which FallingTree and
 * vein miners also reach. Gives xp for {@code state} and may add one extra copy of every drop.
 */
public final class BlockDropHook {
	private BlockDropHook() {}

	public static List<ItemStack> onDrops(BlockState state, Level level, BlockPos pos, Entity entity, ItemStack tool,
			List<ItemStack> drops) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return drops;
		}
		// Clear the placed mark whoever broke it, so the position does not stay marked forever.
		if (consumePlaced(serverLevel, pos) || !(entity instanceof ServerPlayer player)) {
			return drops;
		}
		if (drops.isEmpty()) {
			return drops; // e.g. the half of a double plant that drops nothing
		}
		Optional<BlockXp.Reward> reward = BlockXp.classify(state, tool == null ? ItemStack.EMPTY : tool);
		if (reward.isEmpty()) {
			return drops;
		}
		Skill skill = reward.get().skill();
		// Roll with the level from before this block's xp, so a level-up applies from the next block.
		double chance = bonusChance(skill, SkillService.level(player, skill));
		BlockXp.Reward r = reward.get();
		if (r.bonus()) {
			SkillService.addXp(player, skill, (long) r.xp());
		} else {
			SkillService.addXp(player, skill, r.xp());
		}
		if (!r.bonus() || chance <= 0 || level.getRandom().nextDouble() >= chance) {
			return drops;
		}
		List<ItemStack> out = new ArrayList<>(drops.size() * 2);
		out.addAll(drops);
		for (ItemStack stack : drops) {
			out.add(stack.copy());
		}
		return out;
	}

	private static double bonusChance(Skill skill, int level) {
		SkillBonuses b = SkillService.bonuses();
		return switch (skill) {
			case MINING -> b.miningExtraDropChance(level);
			case WOODCUTTING -> b.woodcuttingExtraDropChance(level);
			case FARMING -> b.farmingExtraYieldChance(level);
			case COMBAT -> 0;
		};
	}

	/** True if a player placed a block at pos; the mark is removed either way. */
	private static boolean consumePlaced(ServerLevel level, BlockPos pos) {
		// Worldgen threads can reach dropResources with the real ServerLevel; never load or block on a chunk there.
		if (!level.getServer().isSameThread()) {
			return false;
		}
		LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
		if (chunk == null) {
			return false;
		}
		PlacedPositions placed = chunk.getAttached(ModAttachments.PLACED);
		if (placed == null || !placed.remove(pos.asLong())) {
			return false;
		}
		if (placed.isEmpty()) {
			chunk.removeAttached(ModAttachments.PLACED);
		}
		chunk.markUnsaved();
		return true;
	}

	/** Records a block made by lava meeting water (stone/cobble/obsidian/basalt generators give no xp). */
	public static void onFluidGenerated(net.minecraft.world.level.LevelAccessor level, BlockPos pos) {
		if (level instanceof ServerLevel serverLevel && serverLevel.getServer().isSameThread()) {
			onPlaced(serverLevel, pos);
		}
	}

	/** Records a player-placed rewardable block. */
	public static void onPlaced(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (!BlockXp.isTrackable(state)) {
			return;
		}
		LevelChunk chunk = level.getChunkAt(pos);
		PlacedPositions placed = chunk.getAttachedOrCreate(ModAttachments.PLACED, PlacedPositions::new);
		if (placed.add(pos.asLong(), BlockXp.isValuable(state))) {
			chunk.markUnsaved();
		}
	}
}
