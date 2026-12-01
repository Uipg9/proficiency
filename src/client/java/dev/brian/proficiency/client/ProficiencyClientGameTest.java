package dev.brian.proficiency.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.brian.proficiency.Proficiency;
import dev.brian.proficiency.core.ProficiencyConfig;
import dev.brian.proficiency.core.Skill;
import dev.brian.proficiency.game.AttributeSync;
import dev.brian.proficiency.game.ModAttachments;
import dev.brian.proficiency.game.PlacedPositions;
import dev.brian.proficiency.game.SkillService;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.function.FailableFunction;

/**
 * In-game test, one sequential run: xp and bonus drops through the real survival break path
 * ({@code gameMode.destroyBlock}), placed-block tracking through the real BlockItem place path, attribute
 * modifiers, combat xp and evade, xp kept on death, the /skills menu (real mouse click) and the K keybind.
 * Drop and evade caps are forced to 1.0 so max-level bonuses are deterministic. Drops are counted in the same
 * server call as the break, so the player cannot pick them up in between.
 */
public class ProficiencyClientGameTest implements FabricClientGameTest {
	/** Player stands at (3.5, 101, 3.5); breaks happen 4+ blocks away so nothing is picked up. */
	private static final BlockPos BREAK_POS = new BlockPos(3, 101, 8);
	private static final BlockPos PLACE_POS = new BlockPos(6, 101, 8);
	private static final BlockPos ZOMBIE_POS = new BlockPos(0, 101, 8);

	/** Defaults, except every drop/yield/evade cap is 1.0 (100% at max level, 0% at level 1). */
	private static final ProficiencyConfig TEST_CONFIG =
		new ProficiencyConfig(50, 0.1, 1.0, 0.5, 1.0, 0.5, 1.0, 1.0, 0.25, 1.0, 1.0, 1.0, 1.0, 1.0);

	private ClientGameTestContext context;
	private TestSingleplayerContext world;

	@Override
	public void runTest(ClientGameTestContext context) {
		this.context = context;
		expect(FabricLoader.getInstance().isModLoaded(Proficiency.MOD_ID), "proficiency is not loaded");
		context.waitForScreen(TitleScreen.class);
		context.waitTicks(40);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			this.world = world;
			context.waitTicks(100);
			world.getServer().runCommand("difficulty normal");
			world.getServer().runCommand("time set day");
			world.getServer().runCommand("gamemode survival @p");
			world.getServer().runCommand("fill -2 100 -2 10 100 12 stone");
			world.getServer().runCommand("fill -2 101 -2 10 105 12 air");
			world.getServer().runCommand("tp @p 3.5 101 3.5 0 0");
			world.getServer().runCommand("kill @e[type=!minecraft:player]");
			context.waitTicks(10);
			try {
				step("1 config", this::config);
				step("2 fresh player", this::freshPlayer);
				step("3 mining xp", this::miningXp);
				step("4 max mining drops", this::maxMiningDrops);
				step("5 placed tracking", this::placedTracking);
				step("6 attributes", this::attributes);
				step("7 woodcutting", this::woodcutting);
				step("8 farming", this::farming);
				step("9 combat xp", this::combatXp);
				step("10 evade", this::evade);
				step("11 death keeps xp", this::death);
				step("12 skills gui", this::gui);
				step("13 keybind", this::keybind);
				// Last, so a failure here does not hide steps 10-13.
				step("9b combat killing blow", this::killingBlow);
				step("14 view another player", this::viewOther);
				step("15 reload config", this::reloadConfig);
			} finally {
				SkillService.setConfigForTesting(ProficiencyConfig.defaults());
			}
		}
	}

	// ---- steps ---------------------------------------------------------------------------------------------

	private void config() {
		world.getServer().runOnServer(server -> SkillService.setConfigForTesting(TEST_CONFIG));
		expect(SkillService.config().equals(TEST_CONFIG), "test config was not applied");
		expect(SkillService.bonuses().miningExtraDropChance(50) == 1.0, "mining drop chance at 50 should be 1.0");
		expect(SkillService.bonuses().miningExtraDropChance(1) == 0.0, "mining drop chance at 1 should be 0.0");
	}

	private void freshPlayer() {
		String bad = onServer(server -> {
			ServerPlayer p = player(server);
			for (Skill s : Skill.values()) {
				if (SkillService.level(p, s) != 1 || SkillService.progress(p).xp(s) != 0) {
					return s + " level " + SkillService.level(p, s) + " xp " + SkillService.progress(p).xp(s);
				}
			}
			for (Identifier id : Set.of(AttributeSync.MINING_SPEED, AttributeSync.WOODCUTTING_SPEED)) {
				if (modifier(p, Attributes.BLOCK_BREAK_SPEED, id) != null) return "has " + id;
			}
			if (modifier(p, Attributes.ATTACK_DAMAGE, AttributeSync.COMBAT_DAMAGE) != null) return "has combat_damage";
			return "";
		});
		expect(bad.isEmpty(), "fresh player should have all skills at level 1, 0 xp and no modifiers: " + bad);
	}

	private void miningXp() {
		double[] iron = onServer(s -> breakAs(s, Blocks.IRON_ORE.defaultBlockState(), pick(), Skill.MINING, Items.RAW_IRON));
		expect(iron[0] == 8, "iron_ore with iron pickaxe: expected 8 Mining xp, got " + iron[0]);
		expect(iron[1] == 1, "iron_ore at level 1: expected 1 raw iron, got " + iron[1]);

		// Non-ore pickaxe blocks: decimal xp clamp(hardness / 15, 0.05, 1). Obsidian (50) gives exactly 1.0.
		double[] obsidian = onServer(s -> breakAs(s, Blocks.OBSIDIAN.defaultBlockState(), new ItemStack(Items.DIAMOND_PICKAXE),
			Skill.MINING, Items.OBSIDIAN));
		expect(obsidian[0] == 1, "obsidian with diamond pickaxe: expected exactly 1 Mining xp, got " + obsidian[0]);
		expect(obsidian[1] == 1, "obsidian should drop 1 obsidian, got " + obsidian[1]);
		// Stone (hardness 1.5) gives 0.1 xp each: 10 natural stone add up to exactly 1 whole xp.
		double[] stone = onServer(s -> {
			double xp = 0;
			long cobble = 0;
			for (int i = 0; i < 10; i++) {
				double[] r = breakAs(s, Blocks.STONE.defaultBlockState(), pick(), Skill.MINING, Items.COBBLESTONE);
				xp += r[0];
				cobble += (long) r[1];
			}
			return new double[] {Math.round(xp * 1e6) / 1e6, cobble};
		});
		expect(Math.abs(stone[0] - 1.0) < 1e-6, "10 stone should give 1.0 Mining xp in total, got " + stone[0]);
		expect(stone[1] == 10, "10 stone should drop 10 cobblestone (no bonus), got " + stone[1]);

		double[] silk = onServer(s -> breakAs(s, Blocks.DIAMOND_ORE.defaultBlockState(), silkPick(s), Skill.MINING, Items.DIAMOND_ORE));
		expect(silk[0] == 0, "silk-touch diamond_ore should give no Mining xp, got " + silk[0]);
		expect(silk[1] == 1, "silk-touch diamond_ore should drop 1 diamond_ore, got " + silk[1]);
	}

	private void maxMiningDrops() {
		// Back to level 1 first: step 3's 8 xp reached level 2, which already has a small bonus chance.
		double[] control = onServer(s -> {
			SkillService.setLevel(player(s), Skill.MINING, 1);
			return breakAs(s, Blocks.IRON_ORE.defaultBlockState(), pick(), Skill.MINING, Items.RAW_IRON);
		});
		expect(control[1] >= 1, "level-1 control iron_ore dropped no raw iron");
		double[] max = onServer(s -> {
			SkillService.setLevel(player(s), Skill.MINING, 50);
			return breakAs(s, Blocks.IRON_ORE.defaultBlockState(), pick(), Skill.MINING, Items.RAW_IRON);
		});
		expect(max[1] == 2 * control[1],
			"Mining 50 iron_ore: expected " + 2 * control[1] + " raw iron (2x level 1), got " + max[1]);
		double[] obsidian = onServer(s -> breakAs(s, Blocks.OBSIDIAN.defaultBlockState(), new ItemStack(Items.DIAMOND_PICKAXE),
			Skill.MINING, Items.OBSIDIAN));
		expect(obsidian[1] == 1, "Mining 50 obsidian: non-ores get no bonus drop, expected 1 obsidian, got " + obsidian[1]);
	}

	private void placedTracking() {
		// Level 1: a placed ore must give no xp (at level 50 xp is clamped, so that check would prove nothing).
		String low = onServer(s -> {
			SkillService.setLevel(player(s), Skill.MINING, 1);
			return placeThenBreak(s, Items.IRON_ORE, Blocks.IRON_ORE, Items.RAW_IRON);
		});
		expect(low.equals("placed/0.0/1/cleared"),
			"placed iron_ore at Mining 1: expected placed/0 xp/1 raw iron/mark cleared, got " + low);
		// Placed obsidian would otherwise give 1.0 xp and placed stone 0.1. Both must give 0.
		String obsidian = onServer(s -> placeThenBreak(s, Items.OBSIDIAN, Blocks.OBSIDIAN, Items.OBSIDIAN));
		expect(obsidian.equals("placed/0.0/1/cleared"),
			"placed obsidian at Mining 1: expected placed/0 xp/1 obsidian/mark cleared, got " + obsidian);
		String stone = onServer(s -> placeThenBreak(s, Items.STONE, Blocks.STONE, Items.COBBLESTONE));
		expect(stone.equals("placed/0.0/1/cleared"),
			"placed stone at Mining 1: expected placed/0 xp/1 cobblestone/mark cleared, got " + stone);
		// Level 50: a placed ore must not get the (100%) extra drop.
		String high = onServer(s -> {
			SkillService.setLevel(player(s), Skill.MINING, 50);
			return placeThenBreak(s, Items.IRON_ORE, Blocks.IRON_ORE, Items.RAW_IRON);
		});
		expect(high.equals("placed/0.0/1/cleared"),
			"placed iron_ore at Mining 50: expected placed/0 xp/1 raw iron (no bonus)/mark cleared, got " + high);
	}

	private void attributes() {
		world.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			SkillService.setLevel(p, Skill.MINING, 50);
			SkillService.setLevel(p, Skill.WOODCUTTING, 1);
			p.setItemInHand(InteractionHand.MAIN_HAND, pick());
		});
		context.waitTicks(5);
		expectModifier(Attributes.BLOCK_BREAK_SPEED, AttributeSync.MINING_SPEED, 0.5, "pickaxe at Mining 50");
		expectModifier(Attributes.BLOCK_BREAK_SPEED, AttributeSync.WOODCUTTING_SPEED, 0, "pickaxe at Mining 50 (woodcutting)");

		world.getServer().runOnServer(s -> player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE)));
		context.waitTicks(5);
		expectModifier(Attributes.BLOCK_BREAK_SPEED, AttributeSync.MINING_SPEED, 0, "axe at Woodcutting 1 (mining)");
		expectModifier(Attributes.BLOCK_BREAK_SPEED, AttributeSync.WOODCUTTING_SPEED, 0, "axe at Woodcutting 1");

		world.getServer().runOnServer(s -> player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
		context.waitTicks(5);
		expectModifier(Attributes.BLOCK_BREAK_SPEED, AttributeSync.MINING_SPEED, 0, "empty hand (mining)");
		expectModifier(Attributes.BLOCK_BREAK_SPEED, AttributeSync.WOODCUTTING_SPEED, 0, "empty hand (woodcutting)");

		world.getServer().runOnServer(s -> SkillService.setLevel(player(s), Skill.COMBAT, 50));
		context.waitTicks(5);
		expectModifier(Attributes.ATTACK_DAMAGE, AttributeSync.COMBAT_DAMAGE, 0.25, "Combat 50");
		world.getServer().runOnServer(s -> SkillService.setLevel(player(s), Skill.COMBAT, 1));
		context.waitTicks(5);
		expectModifier(Attributes.ATTACK_DAMAGE, AttributeSync.COMBAT_DAMAGE, 0, "Combat back to 1");
	}

	private void woodcutting() {
		BlockState log = Blocks.OAK_LOG.defaultBlockState();
		double[] axe = onServer(s -> {
			SkillService.setLevel(player(s), Skill.WOODCUTTING, 1);
			return breakAs(s, log, new ItemStack(Items.IRON_AXE), Skill.WOODCUTTING, Items.OAK_LOG);
		});
		expect(axe[0] == 3, "oak_log with axe: expected 3 Woodcutting xp, got " + axe[0]);
		expect(axe[1] == 1, "oak_log at level 1: expected 1 log, got " + axe[1]);
		double[] punch = onServer(s -> breakAs(s, log, ItemStack.EMPTY, Skill.WOODCUTTING, Items.OAK_LOG));
		expect(punch[0] == 0, "punching oak_log should give no Woodcutting xp, got " + punch[0]);
		expect(punch[1] == 1, "punching oak_log should drop 1 log, got " + punch[1]);
		double[] max = onServer(s -> {
			SkillService.setLevel(player(s), Skill.WOODCUTTING, 50);
			return breakAs(s, log, new ItemStack(Items.IRON_AXE), Skill.WOODCUTTING, Items.OAK_LOG);
		});
		expect(max[1] == 2, "oak_log at Woodcutting 50: expected 2 logs, got " + max[1]);
	}

	private void farming() {
		CropBlock wheat = (CropBlock) Blocks.WHEAT;
		BlockState mature = wheat.getStateForAge(wheat.getMaxAge());
		BlockState young = wheat.getStateForAge(0);
		world.getServer().runOnServer(s -> s.overworld().setBlock(BREAK_POS.below(), Blocks.FARMLAND.defaultBlockState(), Block.UPDATE_ALL));
		double[] ripe = onServer(s -> {
			SkillService.setLevel(player(s), Skill.FARMING, 1);
			return breakAs(s, mature, ItemStack.EMPTY, Skill.FARMING, Items.WHEAT);
		});
		expect(ripe[0] == 4, "mature wheat: expected 4 Farming xp, got " + ripe[0]);
		expect(ripe[1] == 1, "mature wheat at level 1: expected 1 wheat, got " + ripe[1]);
		double[] green = onServer(s -> breakAs(s, young, ItemStack.EMPTY, Skill.FARMING, Items.WHEAT_SEEDS));
		expect(green[0] == 0, "age-0 wheat should give no Farming xp, got " + green[0]);
		expect(green[1] == 1, "age-0 wheat should drop 1 seed, got " + green[1]);
		double[] max = onServer(s -> {
			SkillService.setLevel(player(s), Skill.FARMING, 50);
			return breakAs(s, mature, ItemStack.EMPTY, Skill.FARMING, Items.WHEAT);
		});
		expect(max[1] == 2, "mature wheat at Farming 50: expected 2 wheat, got " + max[1]);
		world.getServer().runOnServer(s -> s.overworld().setBlock(BREAK_POS.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL));
	}

	private void combatXp() {
		// Normal hit: xp == health lost (damage after armor), rounded, at least 1.
		String normal = onServer(s -> {
			ServerPlayer p = player(s);
			SkillService.setLevel(p, Skill.COMBAT, 1);
			Zombie z = zombie(s);
			float before = z.getHealth();
			double xp = xpDelta(p, Skill.COMBAT, () -> z.hurtServer(s.overworld(), s.overworld().damageSources().playerAttack(p), 6f));
			float lost = before - z.getHealth();
			z.discard();
			return xp + "/" + (double) Math.max(1, Math.round(lost)) + "/" + lost;
		});
		String[] n = normal.split("/");
		expect(Float.parseFloat(n[2]) > 0, "zombie took no damage from the player hit");
		expect(n[0].equals(n[1]), "combat xp should equal health lost (" + n[2] + " -> " + n[1] + "), got " + n[0]);

		// Thorns from the player: hurts the zombie, no xp.
		String thorns = onServer(s -> {
			ServerPlayer p = player(s);
			Zombie z = zombie(s);
			float before = z.getHealth();
			double xp = xpDelta(p, Skill.COMBAT, () -> z.hurtServer(s.overworld(), s.overworld().damageSources().thorns(p), 2f));
			float lost = before - z.getHealth();
			z.discard();
			return xp + "/" + (lost > 0);
		});
		expect(thorns.equals("0.0/true"), "thorns damage should hurt the zombie but give 0 Combat xp, got " + thorns);
	}

	/** Combat XP must also be awarded on the hit that kills (Fabric skips AFTER_DAMAGE for a killing blow). */
	private void killingBlow() {
		// Killing blow: xp capped at the target's health before the hit (3), and still awarded on the kill.
		String kill = onServer(s -> {
			ServerPlayer p = player(s);
			SkillService.setLevel(p, Skill.COMBAT, 1);
			Zombie z = zombie(s);
			z.setHealth(3f);
			double xp = xpDelta(p, Skill.COMBAT, () -> z.hurtServer(s.overworld(), s.overworld().damageSources().playerAttack(p), 15f));
			boolean dead = z.isDeadOrDying();
			z.discard();
			return xp + "/" + dead;
		});
		expect(kill.equals("3.0/true"), "killing blow on a 3-health zombie: expected 3 xp and a dead zombie, got " + kill);
		world.getServer().runOnServer(s -> SkillService.setLevel(player(s), Skill.COMBAT, 1));
	}

	private void evade() {
		// Control at Combat 1 (evade chance 0): a mob hit lands, so the evade check below has teeth.
		float control = onServer(s -> hitPlayer(s, 1, z -> s.overworld().damageSources().mobAttack(z)));
		expect(control > 0, "control: at Combat 1 a zombie hit should hurt the player, lost " + control);
		float evaded = onServer(s -> hitPlayer(s, 50, z -> s.overworld().damageSources().mobAttack(z)));
		expect(evaded == 0, "Combat 50 with evade cap 1.0: zombie hit should be evaded, player lost " + evaded);
		// A creeper-style blast: minecraft:explosion caused by the zombie. (damageSources().explosion(z, z) yields
		// minecraft:player_explosion on 26.3, which a player does not take from a non-player, so it is unusable here.)
		Function<LivingEntity, DamageSource> blast = z -> z.level().damageSources().source(DamageTypes.EXPLOSION, z, z);
		float boomControl = onServer(s -> hitPlayer(s, 1, blast));
		expect(boomControl > 0, "control: explosion at Combat 1 should hurt the player, lost " + boomControl);
		float boom = onServer(s -> hitPlayer(s, 50, blast));
		expect(boom > 0, "explosion damage must NOT be evaded at Combat 50, player lost " + boom);
		float thorns = onServer(s -> hitPlayer(s, 50, z -> s.overworld().damageSources().thorns(z)));
		expect(thorns > 0, "thorns damage on the player must NOT be evaded at Combat 50, player lost " + thorns);
		world.getServer().runOnServer(s -> SkillService.setLevel(player(s), Skill.COMBAT, 1));
	}

	private void death() {
		Map<Skill, Long> before = onServer(s -> {
			ServerPlayer p = player(s);
			SkillService.setLevel(p, Skill.MINING, 20);
			SkillService.addXp(p, Skill.FARMING, 5);
			return SkillService.progress(p).asMap();
		});
		expect(before.getOrDefault(Skill.MINING, 0L) > 0, "setup: Mining xp should be > 0 before death");
		world.getServer().runCommand("kill @p");
		context.waitFor(mc -> mc.player != null && mc.player.isDeadOrDying());
		context.waitTicks(5);
		context.runOnClient(mc -> mc.player.respawn());
		world.getServer().waitFor(s -> !s.getPlayerList().getPlayers().isEmpty() && player(s).isAlive());
		context.waitFor(mc -> mc.player != null && mc.player.isAlive());
		context.setScreen(() -> null);
		context.waitTicks(10);
		Map<Skill, Long> after = onServer(s -> SkillService.progress(player(s)).asMap());
		expect(after.equals(before), "skill xp should survive death: before " + before + ", after " + after);
		world.getServer().runCommand("tp @p 3.5 101 3.5 0 0");
		context.waitTicks(5);
	}

	private void gui() {
		context.runOnClient(mc -> mc.player.connection.sendCommand(ProficiencyClient.COMMAND));
		context.waitForScreen(ContainerScreen.class);
		context.waitTicks(10); // let the menu contents sync
		expectSkillsScreen("/skills");
		String icons = context.computeOnClient(mc -> {
			var m = mc.player.containerMenu;
			return m.slots.get(4).getItem().getItem() + "," + m.slots.get(10).getItem().getItem() + ","
				+ m.slots.get(12).getItem().getItem() + "," + m.slots.get(14).getItem().getItem() + ","
				+ m.slots.get(16).getItem().getItem();
		});
		String wantIcons = Items.BOOK + "," + Items.IRON_PICKAXE + "," + Items.IRON_AXE + "," + Items.WHEAT + "," + Items.IRON_SWORD;
		expect(icons.equals(wantIcons), "skills menu icons: expected " + wantIcons + ", got " + icons);
		context.takeScreenshot("skills-gui");

		hover(10);
		context.takeScreenshot("skills-gui-mining-lore");

		boolean before = onServer(s -> SkillService.popupsEnabled(player(s)));
		Item dyeBefore = context.computeOnClient(mc -> mc.player.containerMenu.slots.get(22).getItem().getItem());
		hover(22);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(10);
		boolean after = onServer(s -> SkillService.popupsEnabled(player(s)));
		expect(after == !before, "clicking slot 22 should toggle popups: before " + before + ", after " + after);
		Item dyeAfter = context.computeOnClient(mc -> mc.player.containerMenu.slots.get(22).getItem().getItem());
		Item wantDye = after ? Items.DYE.lime() : Items.DYE.gray();
		expect(dyeAfter == wantDye && dyeAfter != dyeBefore,
			"popups button should show " + wantDye + " after the click, was " + dyeBefore + " now " + dyeAfter);
		context.takeScreenshot("skills-gui-popups-toggled");

		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitFor(mc -> mc.gui.screen() == null);
	}

	private void keybind() {
		context.waitTicks(5);
		expect(context.computeOnClient(mc -> mc.gui.screen() == null), "a screen is still open before pressing K");
		context.getInput().pressKey(InputConstants.KEY_K);
		context.waitForScreen(ContainerScreen.class);
		context.waitTicks(10);
		expectSkillsScreen("K keybind");
		context.takeScreenshot("skills-via-keybind");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
	}

	/** /skills view: a read-only menu of someone else's skills (title names them, no popups toggle). */
	private void viewOther() {
		onServer(server -> {
			ServerPlayer p = player(server);
			ServerPlayer other = net.fabricmc.fabric.api.entity.FakePlayer.get(p.level(),
				new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "Steve2"));
			SkillService.setLevel(other, Skill.FARMING, 7);
			new dev.brian.proficiency.gui.SkillsGui(p, other).open();
			return null;
		});
		context.waitForScreen(ContainerScreen.class);
		context.waitTicks(10);
		String title = context.computeOnClient(mc -> mc.gui.screen().getTitle().getString());
		expect(title.equals("Skills: Steve2"), "view title should name the other player, got " + title);
		String popups = context.computeOnClient(mc -> ((AbstractContainerScreen<?>) mc.gui.screen()).getMenu()
			.slots.get(dev.brian.proficiency.gui.SkillsGui.POPUPS_SLOT).getItem().getItem().toString());
		expect(!popups.contains("dye"), "viewing someone else must not show the popups toggle, got " + popups);
		context.takeScreenshot("skills-view-other");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
	}

	/** /skills reload (op) re-reads config/proficiency.json. */
	private void reloadConfig() {
		java.nio.file.Path file = FabricLoader.getInstance().getConfigDir().resolve("proficiency.json");
		try {
			java.nio.file.Files.writeString(file, "{\"maxLevel\": 60}");
			world.getServer().runCommand("skills reload");
			context.waitTicks(5);
			int max = onServer(server -> SkillService.curve().maxLevel());
			expect(max == 60, "after /skills reload with maxLevel 60 the curve max should be 60, got " + max);
		} catch (java.io.IOException e) {
			throw new AssertionError("could not write " + file, e);
		} finally {
			try {
				java.nio.file.Files.writeString(file, ProficiencyConfig.defaults().toJson());
			} catch (java.io.IOException ignored) {
				// the run dir is wiped between runs anyway
			}
		}
	}

	// ---- server helpers (run on the server thread) ------------------------------------------------------------

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static ItemStack pick() {
		return new ItemStack(Items.IRON_PICKAXE);
	}

	private static ItemStack silkPick(MinecraftServer server) {
		ItemStack stack = pick();
		stack.enchant(server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
		return stack;
	}

	/** Sets the block and breaks it as the survival player holding {@code tool}; returns {xp gained in skill, count of item dropped}. */
	private static double[] breakAs(MinecraftServer server, BlockState state, ItemStack tool, Skill skill, Item counted) {
		ServerPlayer p = player(server);
		p.setItemInHand(InteractionHand.MAIN_HAND, tool.copy());
		clearDrops(server, BREAK_POS);
		server.overworld().setBlock(BREAK_POS, state, Block.UPDATE_ALL);
		double xp = xpDelta(p, skill, () -> expect(p.gameMode.destroyBlock(BREAK_POS), "destroyBlock failed for " + state));
		long count = countDrops(server, BREAK_POS, counted);
		clearDrops(server, BREAK_POS);
		p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		return new double[] {xp, count};
	}

	/**
	 * Places {@code item} through the real BlockItem path ({@code gameMode.useItemOn} on the stone floor's top face),
	 * then breaks it with a diamond pickaxe. Returns "placed|unmarked / xp / dropped count / cleared|still-marked".
	 */
	private static String placeThenBreak(MinecraftServer server, Item item, Block block, Item dropped) {
		ServerPlayer p = player(server);
		ServerLevel level = server.overworld();
		clearDrops(server, PLACE_POS);
		level.setBlock(PLACE_POS, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		BlockPos floor = PLACE_POS.below();
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false);
		InteractionResult r = p.gameMode.useItemOn(p, level, p.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
		expect(r.consumesAction() && level.getBlockState(PLACE_POS).is(block),
			"placing " + item + " via useItemOn failed: " + r + ", block " + level.getBlockState(PLACE_POS));
		String marked = isMarked(level, PLACE_POS) ? "placed" : "unmarked";
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
		double xp = xpDelta(p, Skill.MINING, () -> expect(p.gameMode.destroyBlock(PLACE_POS), "destroyBlock failed on placed " + block));
		long raw = countDrops(server, PLACE_POS, dropped);
		clearDrops(server, PLACE_POS);
		p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		return marked + "/" + xp + "/" + raw + "/" + (isMarked(level, PLACE_POS) ? "still-marked" : "cleared");
	}

	private static boolean isMarked(ServerLevel level, BlockPos pos) {
		PlacedPositions placed = level.getChunkAt(pos).getAttached(ModAttachments.PLACED);
		return placed != null && placed.contains(pos.asLong());
	}

	/** Whole plus fractional xp for a skill. */
	private static double totalXp(ServerPlayer p, Skill skill) {
		return SkillService.progress(p).xp(skill) + SkillService.partialXp(p, skill);
	}

	/** Total (whole + fractional) xp gained by the action, rounded to 1e-6 so float noise does not matter. */
	private static double xpDelta(ServerPlayer p, Skill skill, Runnable action) {
		double before = totalXp(p, skill);
		action.run();
		return Math.round((totalXp(p, skill) - before) * 1e6) / 1e6;
	}

	private static Zombie zombie(MinecraftServer server) {
		Zombie z = EntityTypes.ZOMBIE.spawn(server.overworld(), ZOMBIE_POS, EntitySpawnReason.COMMAND);
		expect(z != null, "could not spawn a zombie");
		z.setNoAi(true);
		z.damageCooldownTime = 0;
		return z;
	}

	/** Full-health player at the given Combat level takes 4 damage from the source; returns the health lost. */
	private static float hitPlayer(MinecraftServer server, int combatLevel, Function<LivingEntity, DamageSource> source) {
		ServerPlayer p = player(server);
		SkillService.setLevel(p, Skill.COMBAT, combatLevel);
		p.setHealth(p.getMaxHealth());
		p.damageCooldownTime = 0; // 26.3 i-frames (invulnerableTime is no longer checked)
		Zombie z = zombie(server);
		float before = p.getHealth();
		p.hurtServer(server.overworld(), source.apply(z), 4f);
		float lost = before - p.getHealth();
		z.discard();
		p.setHealth(p.getMaxHealth());
		p.damageCooldownTime = 0; // 26.3 i-frames (invulnerableTime is no longer checked)
		return lost;
	}

	private static long countDrops(MinecraftServer server, BlockPos pos, Item item) {
		return server.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).stream()
			.filter(e -> e.getItem().is(item)).mapToLong(e -> e.getItem().getCount()).sum();
	}

	private static void clearDrops(MinecraftServer server, BlockPos pos) {
		server.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).forEach(ItemEntity::discard);
	}

	private static AttributeModifier modifier(LivingEntity e, Holder<Attribute> attribute, Identifier id) {
		AttributeInstance inst = e.getAttribute(attribute);
		return inst == null ? null : inst.getModifier(id);
	}

	// ---- client helpers -------------------------------------------------------------------------------------

	/**
	 * Checks the modifier on the server player and, for client-syncable attributes (block_break_speed), on the
	 * client player too. attack_damage is not syncable in vanilla (damage is server-side), so it is server-only.
	 * wanted 0 means absent.
	 */
	private void expectModifier(Holder<Attribute> attribute, Identifier id, double wanted, String when) {
		Double server = onServer(s -> amount(modifier(player(s), attribute, id)));
		boolean synced = attribute.value().isClientSyncable();
		Double client = synced ? context.computeOnClient(mc -> amount(modifier(mc.player, attribute, id))) : server;
		for (Double got : new Double[] {server, client}) {
			boolean ok = wanted == 0 ? got == null : got != null && Math.abs(got - wanted) < 1e-6;
			expect(ok, when + ": " + id + " expected " + (wanted == 0 ? "absent" : wanted)
				+ ", server " + server + ", client " + client);
		}
	}

	private static Double amount(AttributeModifier m) {
		return m == null ? null : m.amount();
	}

	private void expectSkillsScreen(String how) {
		String title = context.computeOnClient(mc -> mc.gui.screen() == null ? "<none>" : mc.gui.screen().getTitle().getString());
		expect(title.equals("Skills"), how + ": expected the \"Skills\" container screen, got " + title);
	}

	/** Moves the real cursor to the centre of a menu slot. */
	private void hover(int menuIndex) {
		double[] pos = context.computeOnClient(mc -> {
			try {
				AbstractContainerScreen<?> cs = (AbstractContainerScreen<?>) mc.gui.screen();
				Field l = AbstractContainerScreen.class.getDeclaredField("leftPos");
				Field t = AbstractContainerScreen.class.getDeclaredField("topPos");
				l.setAccessible(true);
				t.setAccessible(true);
				Slot sl = cs.getMenu().slots.get(menuIndex);
				double scale = mc.getWindow().getGuiScale();
				return new double[] {(l.getInt(cs) + sl.x + 8) * scale, (t.getInt(cs) + sl.y + 8) * scale};
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
		});
		context.getInput().setCursorPos(pos[0], pos[1]);
		context.waitTicks(3);
	}

	private <T> T onServer(FailableFunction<MinecraftServer, T, RuntimeException> f) {
		return world.getServer().computeOnServer(f);
	}

	private static void step(String name, Runnable body) {
		try {
			body.run();
		} catch (AssertionError e) {
			throw new AssertionError("[step " + name + "] " + e.getMessage(), e);
		}
		System.out.println("[proficiency-gametest] PASS " + name);
	}

	private static void expect(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
