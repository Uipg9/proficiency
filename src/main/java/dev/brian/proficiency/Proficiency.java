package dev.brian.proficiency;

import dev.brian.proficiency.game.GameEvents;
import dev.brian.proficiency.game.ModAttachments;
import dev.brian.proficiency.game.SkillService;
import dev.brian.proficiency.gui.SkillsCommands;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Proficiency implements ModInitializer {
	public static final String MOD_ID = "proficiency";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		SkillService.loadConfig(FabricLoader.getInstance().getConfigDir());
		ModAttachments.init();
		GameEvents.register();
		CommandRegistrationCallback.EVENT.register(SkillsCommands::register);
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	/** Translation key following the vanilla convention: {@code category.modid.path}. */
	public static String langKey(String category, String path) {
		return category + "." + MOD_ID + "." + path;
	}
}
