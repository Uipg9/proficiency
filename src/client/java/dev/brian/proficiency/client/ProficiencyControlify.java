package dev.brian.proficiency.client;

import dev.brian.proficiency.Proficiency;
import dev.isxander.controlify.api.ControlifyEntrypoint;
import dev.isxander.controlify.api.action.ActionEvents;
import dev.isxander.controlify.api.action.ActionSpec;
import dev.isxander.controlify.api.action.BuiltinActionLayers;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Optional Controlify hook: only loaded by Controlify's "controlify" entrypoint, so the mod runs fine
 * without it. Adds an unbound controller action that emulates the Open Skills key; its entry in
 * assets/controlify/controller/radial_icons.json makes it a radial menu candidate. The /skills menu is a vanilla
 * container screen, so Controlify drives it natively.
 */
public class ProficiencyControlify implements ControlifyEntrypoint {
	@Override
	public void onControlifyInitialize() {
		Identifier id = Identifier.fromNamespaceAndPath(Proficiency.MOD_ID, ProficiencyClient.KEY_PATH);
		ActionEvents.REGISTER_ACTIONS.subscribeForever(actions -> actions.register(ActionSpec.builder()
			.id(id)
			.name(Component.translatable(ProficiencyClient.KEY_NAME))
			.category(Component.translatable(ProficiencyClient.CATEGORY_LANG_KEY))
			.layer(BuiltinActionLayers.IN_GAME)
			.build()));
		ActionEvents.REGISTER_PROXIES.subscribeForever(proxies -> proxies.proxyKeyMapping(id, ProficiencyClient.openSkillsKey()));
	}
}
