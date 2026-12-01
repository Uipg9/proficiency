package dev.brian.proficiency.game;

import dev.brian.proficiency.core.Skill;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;

/** Evade for players and combat xp for damaging mobs. */
public final class CombatHooks {
	/** Target health right before a player's hit, filled in ALLOW_DAMAGE and cleared every tick. */
	private static final Map<LivingEntity, Float> HEALTH_BEFORE = new IdentityHashMap<>();

	private CombatHooks() {}

	/** ServerLivingEntityEvents.ALLOW_DAMAGE. Returns false to cancel (evade). */
	static boolean allowDamage(LivingEntity victim, DamageSource source, float amount) {
		if (victim instanceof ServerPlayer player && tryEvade(player, source)) {
			return false;
		}
		if (source.getEntity() instanceof ServerPlayer && victim instanceof Mob) {
			HEALTH_BEFORE.put(victim, victim.getHealth());
		}
		return true;
	}

	private static boolean tryEvade(ServerPlayer player, DamageSource source) {
		if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == player) {
			return false;
		}
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypeTags.IS_EXPLOSION)
				|| source.is(DamageTypes.THORNS)) {
			return false;
		}
		if (player.getInvulnerableTime() > 10 || player.isBlocking()) {
			return false;
		}
		double chance = SkillService.bonuses().combatEvadeChance(SkillService.level(player, Skill.COMBAT));
		if (chance <= 0 || player.getRandom().nextDouble() >= chance) {
			return false;
		}
		player.sendOverlayMessage(Component.literal("Evaded!").withStyle(ChatFormatting.YELLOW));
		SkillService.playSoundTo(player, SoundEvents.PLAYER_ATTACK_NODAMAGE, 1.0f, 1.2f);
		return true;
	}

	/** ServerLivingEntityEvents.AFTER_DAMAGE. */
	static void afterDamage(LivingEntity victim, DamageSource source, float baseDamageTaken, float damageTaken,
			boolean blocked) {
		Float before = HEALTH_BEFORE.remove(victim);
		if (before == null || !(source.getEntity() instanceof ServerPlayer player) || !(victim instanceof Mob)) {
			return;
		}
		if (source.is(DamageTypes.THORNS) || source.is(DamageTypeTags.IS_EXPLOSION)) {
			return;
		}
		if (victim instanceof OwnableEntity pet && pet.getOwner() == player) {
			return;
		}
		long xp = GameMath.combatXp(damageTaken, before);
		if (xp > 0) {
			SkillService.addXp(player, Skill.COMBAT, xp);
		}
	}

	/**
	 * ServerLivingEntityEvents.AFTER_DEATH. Fabric's AFTER_DAMAGE does not fire for the hit that kills, so the
	 * killing blow is paid here: the damage was at least the health left, so xp = health before the hit.
	 */
	static void afterDeath(LivingEntity victim, DamageSource source) {
		Float before = HEALTH_BEFORE.get(victim);
		if (before == null) {
			return; // already paid by AFTER_DAMAGE, or not a player hit
		}
		afterDamage(victim, source, before, before, false);
	}

	static void clear() {
		HEALTH_BEFORE.clear();
	}

	static void endTick() {
		HEALTH_BEFORE.clear();
	}
}
