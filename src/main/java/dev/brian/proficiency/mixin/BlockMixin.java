package dev.brian.proficiency.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.brian.proficiency.game.BlockDropHook;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Skill xp and bonus drops on the one drop path that vanilla, FallingTree and vein miners all use. */
@Mixin(Block.class)
public abstract class BlockMixin {
	@ModifyExpressionValue(
		method = "dropResources(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;"
			+ "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;"
			+ "Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;getDrops("
			+ "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;"
			+ "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;"
			+ "Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemInstance;)Ljava/util/List;"))
	private static List<ItemStack> proficiency$onDrops(List<ItemStack> drops, BlockState state, Level level,
			BlockPos pos, BlockEntity blockEntity, Entity entity, ItemStack tool) {
		return BlockDropHook.onDrops(state, level, pos, entity, tool, drops);
	}
}
