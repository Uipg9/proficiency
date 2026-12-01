package dev.brian.proficiency.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.brian.proficiency.game.BlockDropHook;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lava meeting water (cobblestone, obsidian, basalt): mark the result like a placed block, so generators give no xp. */
@Mixin(LiquidBlock.class)
public abstract class FluidGeneratedMixin {
	@WrapOperation(method = "shouldSpreadLiquid", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
	private boolean proficiency$markGenerated(Level level, BlockPos pos, BlockState state, Operation<Boolean> original) {
		boolean changed = original.call(level, pos, state);
		if (changed) {
			BlockDropHook.onFluidGenerated(level, pos);
		}
		return changed;
	}
}
