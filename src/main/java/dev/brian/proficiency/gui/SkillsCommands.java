package dev.brian.proficiency.gui;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.brian.proficiency.core.Skill;
import dev.brian.proficiency.game.SkillService;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** /skills (menu), /skills popups on|off, /skills view <player>, and the OP commands /skills set, reset and reload. */
public final class SkillsCommands {
	private SkillsCommands() {}

	public static void register(CommandDispatcher<CommandSourceStack> d, CommandBuildContext ctx, Commands.CommandSelection env) {
		d.register(Commands.literal("skills")
			.executes(c -> open(c.getSource()))
			.then(Commands.literal("popups")
				.then(Commands.literal("on").executes(c -> popups(c.getSource(), true)))
				.then(Commands.literal("off").executes(c -> popups(c.getSource(), false))))
			.then(Commands.literal("view")
				.then(Commands.argument("player", EntityArgument.player())
					.executes(c -> view(c.getSource(), EntityArgument.getPlayer(c, "player")))))
			.then(Commands.literal("reload")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.executes(c -> reload(c.getSource())))
			.then(Commands.literal("set")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(Commands.argument("player", EntityArgument.player())
					.then(Commands.argument("skill", StringArgument.word())
						.suggests(SuggestionProviders.serverOnly((server, c, b) ->
							SuggestionContext.suggest(Arrays.stream(Skill.values()).map(Skill::id), b)))
						.then(Commands.argument("level", IntegerArgument.integer(1))
							.executes(c -> set(c.getSource(), EntityArgument.getPlayer(c, "player"),
								StringArgument.getString(c, "skill"), IntegerArgument.getInteger(c, "level")))))))
			.then(Commands.literal("reset")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(Commands.argument("player", EntityArgument.player())
					.executes(c -> reset(c.getSource(), EntityArgument.getPlayer(c, "player"))))));
	}

	private static int open(CommandSourceStack source) throws CommandSyntaxException {
		ServerPlayer p = source.getPlayerOrException();
		new SkillsGui(p).open();
		return Command.SINGLE_SUCCESS;
	}

	private static int view(CommandSourceStack source, ServerPlayer target) throws CommandSyntaxException {
		ServerPlayer p = source.getPlayerOrException();
		new SkillsGui(p, target).open();
		return Command.SINGLE_SUCCESS;
	}

	private static int reload(CommandSourceStack source) {
		SkillService.loadConfig(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir());
		int max = SkillService.curve().maxLevel();
		source.sendSuccess(() -> Component.literal("Reloaded config/proficiency.json (max level " + max + ")."), true);
		return Command.SINGLE_SUCCESS;
	}

	private static int popups(CommandSourceStack source, boolean on) throws CommandSyntaxException {
		ServerPlayer p = source.getPlayerOrException();
		SkillService.setPopups(p, on);
		source.sendSuccess(() -> Component.literal("XP popups " + (on ? "on" : "off") + "."), false);
		return Command.SINGLE_SUCCESS;
	}

	private static int set(CommandSourceStack source, ServerPlayer target, String skillId, int level) {
		Optional<Skill> skill = Skill.byId(skillId);
		if (skill.isEmpty()) {
			source.sendFailure(Component.literal("Unknown skill: " + skillId));
			return 0;
		}
		int max = SkillService.curve().maxLevel();
		if (level > max) {
			source.sendFailure(Component.literal("Level must be between 1 and " + max + "."));
			return 0;
		}
		SkillService.setLevel(target, skill.get(), level);
		String name = target.getName().getString();
		source.sendSuccess(() -> Component.literal("Set " + name + "'s " + skill.get().displayName() + " to level " + level + "."), true);
		return Command.SINGLE_SUCCESS;
	}

	private static int reset(CommandSourceStack source, ServerPlayer target) {
		SkillService.reset(target);
		String name = target.getName().getString();
		source.sendSuccess(() -> Component.literal("Reset all skills of " + name + "."), true);
		return Command.SINGLE_SUCCESS;
	}
}
