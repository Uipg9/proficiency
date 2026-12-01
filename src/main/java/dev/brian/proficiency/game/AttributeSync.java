package dev.brian.proficiency.game;

import dev.brian.proficiency.Proficiency;
import dev.brian.proficiency.core.Skill;
import dev.brian.proficiency.core.SkillBonuses;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

/**
 * Keeps the transient skill modifiers in sync with level and held item, once per server tick. Only touches an
 * attribute when the wanted amount changes, so the attribute packet is not re-sent every tick.
 */
public final class AttributeSync {
	public static final Identifier MINING_SPEED = Proficiency.id("mining_speed");
	public static final Identifier WOODCUTTING_SPEED = Proficiency.id("woodcutting_speed");
	public static final Identifier COMBAT_DAMAGE = Proficiency.id("combat_damage");

	private AttributeSync() {}

	static void tick(MinecraftServer server) {
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			sync(p);
		}
	}

	public static void sync(ServerPlayer p) {
		SkillBonuses b = SkillService.bonuses();
		ItemStack held = p.getMainHandItem();
		double mining = held.is(ItemTags.PICKAXES) ? b.miningSpeed(SkillService.level(p, Skill.MINING)) : 0;
		double wood = held.is(ItemTags.AXES) ? b.woodcuttingSpeed(SkillService.level(p, Skill.WOODCUTTING)) : 0;
		double damage = b.combatDamage(SkillService.level(p, Skill.COMBAT));
		apply(p, Attributes.BLOCK_BREAK_SPEED, MINING_SPEED, mining);
		apply(p, Attributes.BLOCK_BREAK_SPEED, WOODCUTTING_SPEED, wood);
		apply(p, Attributes.ATTACK_DAMAGE, COMBAT_DAMAGE, damage);
	}

	private static void apply(ServerPlayer p, Holder<Attribute> attribute, Identifier id, double wanted) {
		AttributeInstance inst = p.getAttribute(attribute);
		if (inst == null) {
			return;
		}
		AttributeModifier current = inst.getModifier(id);
		switch (GameMath.modifierAction(current != null, current == null ? 0 : current.amount(), wanted)) {
			case NONE -> { }
			case REMOVE -> inst.removeModifier(id);
			case SET -> inst.addOrUpdateTransientModifier(
				new AttributeModifier(id, wanted, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}
}
