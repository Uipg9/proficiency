package dev.brian.proficiency.game;

import com.mojang.serialization.Codec;
import dev.brian.proficiency.Proficiency;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

public final class ModAttachments {
	/** Per-player xp and settings. Survives death. */
	public static final AttachmentType<SkillData> SKILLS = AttachmentRegistry.create(Proficiency.id("skills"),
		b -> b.persistent(SkillData.CODEC).copyOnDeath().initializer(() -> SkillData.EMPTY));

	/** Per-chunk packed BlockPos longs of rewardable blocks a player placed (anti-exploit). Mutable; mark the chunk unsaved. */
	public static final AttachmentType<PlacedPositions> PLACED = AttachmentRegistry.create(Proficiency.id("placed"),
		b -> b.persistent(Codec.LONG_STREAM.xmap(PlacedPositions::of, PlacedPositions::stream)));

	private ModAttachments() {}

	/** Forces class loading so the attachments register during mod init. */
	public static void init() {}
}
