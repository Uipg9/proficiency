package dev.brian.proficiency.game;

import dev.brian.proficiency.Proficiency;
import dev.brian.proficiency.core.ProficiencyConfig;
import dev.brian.proficiency.core.Skill;
import dev.brian.proficiency.core.SkillBonuses;
import dev.brian.proficiency.core.SkillProgress;
import dev.brian.proficiency.core.XpCurve;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Server-side skill state: config, xp changes, popups and level-up messages. */
public final class SkillService {
	private static final String FILE_NAME = "proficiency.json";

	private static volatile ProficiencyConfig config = ProficiencyConfig.defaults();
	private static volatile XpCurve curve = config.curve();
	private static volatile SkillBonuses bonuses = new SkillBonuses(config);

	/** Xp gained this tick per player per skill; flushed as one action-bar popup at the end of the tick. */
	private static final Map<UUID, EnumMap<Skill, Double>> PENDING = new HashMap<>();

	private SkillService() {}

	public static ProficiencyConfig config() {
		return config;
	}

	public static XpCurve curve() {
		return curve;
	}

	public static SkillBonuses bonuses() {
		return bonuses;
	}

	/** Reads configDir/proficiency.json; writes defaults if missing; a bad file logs a warning and uses defaults. */
	public static void loadConfig(Path configDir) {
		Path file = configDir.resolve(FILE_NAME);
		ProficiencyConfig loaded = ProficiencyConfig.defaults();
		if (Files.exists(file)) {
			try {
				loaded = ProficiencyConfig.parse(Files.readString(file, StandardCharsets.UTF_8));
			} catch (IOException | IllegalArgumentException e) {
				Proficiency.LOGGER.warn("Could not read {}, using defaults: {}", file, e.getMessage());
			}
		} else {
			try {
				Files.createDirectories(configDir);
				Files.writeString(file, loaded.toJson(), StandardCharsets.UTF_8);
			} catch (IOException e) {
				Proficiency.LOGGER.warn("Could not write default {}: {}", file, e.getMessage());
			}
		}
		apply(loaded);
	}

	public static void setConfigForTesting(ProficiencyConfig c) {
		apply(c);
	}

	private static void apply(ProficiencyConfig c) {
		config = c;
		curve = c.curve();
		bonuses = new SkillBonuses(c);
	}

	private static SkillData data(ServerPlayer p) {
		return p.getAttachedOrCreate(ModAttachments.SKILLS);
	}

	public static SkillProgress progress(ServerPlayer p) {
		return data(p).progress();
	}

	public static int level(ServerPlayer p, Skill s) {
		return curve.levelFor(progress(p).xp(s));
	}

	/** Adds base xp times the config multiplier; batches the popup and announces level-ups. */
	public static void addXp(ServerPlayer p, Skill s, long baseAmount) {
		long amount = GameMath.applyMultiplier(baseAmount, config.xpMultiplier(s));
		if (amount > 0) {
			grant(p, s, data(p), amount, amount);
		}
	}

	/**
	 * Adds decimal xp (e.g. 0.1 for stone) times the config multiplier. The fraction is stored per skill and
	 * turns into whole xp as it adds up, so ten stone blocks give exactly 1 xp.
	 */
	public static void addXp(ServerPlayer p, Skill s, double baseAmount) {
		double amount = baseAmount * config.xpMultiplier(s);
		if (!(amount > 0)) {
			return;
		}
		SkillData data = data(p);
		if (data.progress().xp(s) >= curve.maxXp()) {
			return; // maxed: nothing to store
		}
		GameMath.Split split = GameMath.split(data.partial(s), amount);
		data = data.withPartial(s, split.remainder());
		if (split.whole() > 0) {
			grant(p, s, data, split.whole(), amount);
		} else {
			p.setAttached(ModAttachments.SKILLS, data);
			queuePopup(p, data, s, amount);
		}
	}

	/** Fraction of an xp point stored for a skill (not yet counted in {@link #progress}). */
	public static double partialXp(ServerPlayer p, Skill s) {
		return data(p).partial(s);
	}

	private static void grant(ServerPlayer p, Skill s, SkillData data, long whole, double shown) {
		SkillProgress.Result r = data.progress().add(s, whole, curve);
		if (r.gained() <= 0) {
			return;
		}
		SkillData next = data.withProgress(r.progress());
		if (r.progress().xp(s) >= curve.maxXp()) {
			next = next.withPartial(s, 0);
		}
		p.setAttached(ModAttachments.SKILLS, next);
		queuePopup(p, next, s, shown);
		if (r.leveledUp()) {
			announceLevelUp(p, s, r.newLevel());
		}
	}

	private static void queuePopup(ServerPlayer p, SkillData data, Skill s, double shown) {
		if (data.popups()) {
			PENDING.computeIfAbsent(p.getUUID(), u -> new EnumMap<>(Skill.class)).merge(s, shown, Double::sum);
		}
	}

	public static void setLevel(ServerPlayer p, Skill s, int level) {
		SkillData data = data(p);
		SkillProgress next = data.progress().withXp(s, curve.xpForLevel(level), curve);
		p.setAttached(ModAttachments.SKILLS, data.withProgress(next).withPartial(s, 0));
	}

	public static void reset(ServerPlayer p) {
		p.setAttached(ModAttachments.SKILLS, new SkillData(Map.of(), data(p).popups(), Map.of()));
		PENDING.remove(p.getUUID());
	}

	public static boolean popupsEnabled(ServerPlayer p) {
		return data(p).popups();
	}

	public static void setPopups(ServerPlayer p, boolean on) {
		p.setAttached(ModAttachments.SKILLS, data(p).withPopups(on));
		if (!on) {
			PENDING.remove(p.getUUID());
		}
	}

	public static List<Component> bonusLines(Skill s, int level) {
		List<Component> out = new ArrayList<>();
		for (String line : GameText.bonusLines(s, level, bonuses)) {
			out.add(Component.literal(line));
		}
		return out;
	}

	/** Plays a sound only for this player (not broadcast to others nearby). */
	public static void playSoundTo(ServerPlayer p, SoundEvent sound, float volume, float pitch) {
		p.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound),
			SoundSource.PLAYERS, p.getX(), p.getY(), p.getZ(), volume, pitch, p.getRandom().nextLong()));
	}

	private static void announceLevelUp(ServerPlayer p, Skill s, int level) {
		boolean max = level >= curve.maxLevel();
		String headline = max ? GameText.maxLevel(s, curve.maxLevel()) : GameText.levelUp(s, level);
		p.sendSystemMessage(Component.literal(headline).withStyle(max ? ChatFormatting.GOLD : ChatFormatting.GREEN));
		for (Component line : bonusLines(s, level)) {
			p.sendSystemMessage(Component.literal(" - ").append(line).withStyle(ChatFormatting.GRAY));
		}
		playSoundTo(p, SoundEvents.PLAYER_LEVELUP, 0.75f, 1.0f);
	}

	/** END_SERVER_TICK: shows one action-bar line per player for everything gained this tick. */
	static void clearPending() {
		PENDING.clear();
	}

	static void flushPopups(MinecraftServer server) {
		if (PENDING.isEmpty()) {
			return;
		}
		for (Map.Entry<UUID, EnumMap<Skill, Double>> e : PENDING.entrySet()) {
			ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
			if (p == null) {
				continue;
			}
			SkillProgress progress = progress(p);
			StringBuilder line = new StringBuilder();
			e.getValue().forEach((skill, gained) -> {
				long xp = progress.xp(skill);
				int level = curve.levelFor(xp);
				if (!line.isEmpty()) {
					line.append("   ");
				}
				line.append(GameText.popup(skill, gained, level, curve.progressToNext(xp), level >= curve.maxLevel()));
			});
			p.sendOverlayMessage(Component.literal(line.toString()).withStyle(ChatFormatting.AQUA));
		}
		PENDING.clear();
	}
}
