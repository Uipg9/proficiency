package dev.brian.proficiency.mixin;

import dev.brian.proficiency.game.BlockDropHook;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Marks player-placed ores/logs/melons/pumpkins so breaking them again gives no xp or bonus. */
@Mixin(BlockItem.class)
public abstract class BlockItemMixin {
	@Inject(method = "place(Lnet/minecraft/world/item/context/BlockPlaceContext;)Lnet/minecraft/world/InteractionResult;",
		at = @At("RETURN"))
	private void proficiency$markPlaced(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
		if (cir.getReturnValue().consumesAction()
				&& context.getPlayer() instanceof ServerPlayer
				&& context.getLevel() instanceof ServerLevel level) {
			BlockDropHook.onPlaced(level, context.getClickedPos());
		}
	}
}
