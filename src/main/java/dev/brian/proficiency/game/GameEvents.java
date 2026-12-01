package dev.brian.proficiency.game;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/** Registers the server-side event listeners. */
public final class GameEvents {
	private GameEvents() {}

	public static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register(CombatHooks::allowDamage);
		ServerLivingEntityEvents.AFTER_DAMAGE.register(CombatHooks::afterDamage);
		ServerLivingEntityEvents.AFTER_DEATH.register(CombatHooks::afterDeath);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			AttributeSync.tick(server);
			SkillService.flushPopups(server);
			CombatHooks.endTick();
		});
		// Singleplayer reuses the JVM across worlds: drop per-world state when a server stops.
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			CombatHooks.clear();
			SkillService.clearPending();
		});
	}
}
