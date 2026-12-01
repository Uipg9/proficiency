package dev.brian.proficiency.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.brian.proficiency.Proficiency;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

/**
 * Registers the "Open Skills" key (K, rebindable in Controls). It just sends /skills, so the menu
 * itself stays server-side. With Controlify installed, {@link ProficiencyControlify} adds an
 * unbound controller binding that presses this key.
 */
public class ProficiencyClient implements ClientModInitializer {
	/** Command sent on key press (same as typing /skills). */
	public static final String COMMAND = "skills";
	public static final String KEY_PATH = "open_skills";
	public static final String KEY_NAME = "key." + Proficiency.MOD_ID + "." + KEY_PATH;
	public static final String CATEGORY_PATH = "proficiency";
	public static final String CATEGORY_LANG_KEY = "key.category." + Proficiency.MOD_ID + "." + CATEGORY_PATH;

	private static KeyMapping openSkills;

	/** The Open Skills key, registered on first use (Controlify's entrypoint may run before ours). */
	public static synchronized KeyMapping openSkillsKey() {
		if (openSkills == null) {
			KeyMapping.Category category = KeyMapping.Category.register(
				Identifier.fromNamespaceAndPath(Proficiency.MOD_ID, CATEGORY_PATH));
			openSkills = KeyMappingHelper.registerKeyMapping(
				new KeyMapping(KEY_NAME, InputConstants.Type.KEYBOARD, InputConstants.KEY_K, category));
		}
		return openSkills;
	}

	@Override
	public void onInitializeClient() {
		KeyMapping key = openSkillsKey();
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (key.consumeClick()) {
				if (mc.player != null && mc.gui.screen() == null) {
					mc.player.connection.sendCommand(COMMAND);
				}
			}
		});
	}
}
