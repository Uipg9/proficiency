package dev.brian.proficiency.client;

import dev.brian.proficiency.Proficiency;
import dev.isxander.controlify.api.ControlifyApi;
import dev.isxander.controlify.api.entrypoint.ControlifyEntrypoint;
import dev.isxander.controlify.api.entrypoint.InitContext;
import dev.isxander.controlify.api.entrypoint.PreInitContext;
import dev.isxander.controlify.bindings.BindContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;

/**
 * Optional Controlify hook: only loaded by Controlify's "controlify" entrypoint, so the mod runs fine
 * without it. Adds an unbound controller binding that emulates the Open Skills key; its entry in
 * assets/controlify/radial_icons.json makes it a radial menu candidate. The /skills menu is a vanilla
 * container screen, so Controlify drives it natively.
 */
public class ProficiencyControlify implements ControlifyEntrypoint {
	@Override
	public void onControlifyPreInit(PreInitContext ctx) {
		KeyMapping key = ProficiencyClient.openSkillsKey();
		ctx.bindings().registerBinding(builder -> builder
			.id(Proficiency.MOD_ID, ProficiencyClient.KEY_PATH)
			.name(Component.translatable(ProficiencyClient.KEY_NAME))
			.category(Component.translatable(ProficiencyClient.CATEGORY_LANG_KEY))
			.allowedContexts(BindContext.IN_GAME)
			.addKeyCorrelation(key)
			.keyEmulation(key));
	}

	@Override
	public void onControlifyInit(InitContext ctx) {}

	@Override
	public void onControllersDiscovered(ControlifyApi controlify) {}
}
