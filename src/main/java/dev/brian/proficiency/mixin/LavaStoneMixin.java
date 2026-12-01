package dev.brian.proficiency.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.brian.proficiency.game.BlockDropHook;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.LavaFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lava flowing down into water makes stone: mark it like a placed block, so stone generators give no xp. */
@Mixin(LavaFluid.class)
public abstract class LavaStoneMixin {
	@WrapOperation(method = "spreadTo", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/LevelAccessor;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
	private boolean proficiency$markGenerated(LevelAccessor level, BlockPos pos, BlockState state, Operation<Boolean> original) {
		boolean changed = original.call(level, pos, state);
		if (changed) {
			BlockDropHook.onFluidGenerated(level, pos);
		}
		return changed;
	}
}
