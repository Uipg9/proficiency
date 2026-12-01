package dev.brian.proficiency.gui;

import dev.brian.proficiency.core.Skill;
import dev.brian.proficiency.core.XpCurve;
import dev.brian.proficiency.game.SkillService;
import eu.pb4.sgui.api.ClickType;
import eu.pb4.sgui.api.elements.GuiElementBuilder;
import eu.pb4.sgui.api.gui.SimpleGui;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * The /skills menu: a server-side 3-row chest (sgui), so no client mod is needed and controllers
 * (Controlify) drive it like any vanilla container. Every action is a plain left click.
 */
public final class SkillsGui extends SimpleGui {
	public static final String TITLE = "Skills";
	public static final int TOTAL_SLOT = 4;
	public static final int POPUPS_SLOT = 22;
	private static final int SIZE = 27;
	/** Redraw once a second so XP gained with the menu open shows up. */
	private static final int REFRESH_TICKS = 20;

	private int ticks = 0;
	/** Whose skills are shown; the viewer ({@code player}) unless opened with /skills view. */
	private final ServerPlayer subject;

	public SkillsGui(ServerPlayer player) {
		this(player, player);
	}

	/** Read-only view of another player's skills (no popups toggle). */
	public SkillsGui(ServerPlayer viewer, ServerPlayer subject) {
		super(MenuType.GENERIC_9x3, viewer, false);
		this.subject = subject;
		setTitle(Component.literal(viewer == subject ? TITLE : TITLE + ": " + subject.getName().getString()));
		setLockPlayerInventory(true);
		refresh();
	}

	/** Menu slot of a skill's icon. */
	public static int slotOf(Skill skill) {
		return switch (skill) {
			case MINING -> 10;
			case WOODCUTTING -> 12;
			case FARMING -> 14;
			case COMBAT -> 16;
		};
	}

	private static Item iconOf(Skill skill) {
		return switch (skill) {
			case MINING -> Items.IRON_PICKAXE;
			case WOODCUTTING -> Items.IRON_AXE;
			case FARMING -> Items.WHEAT;
			case COMBAT -> Items.IRON_SWORD;
		};
	}

	private static MutableComponent plain(String s, ChatFormatting color) {
		return Component.literal(s).withStyle(Style.EMPTY.withItalic(false).withColor(color));
	}

	/** Hides the tool's "When in Main Hand: Attack Damage" lines so only our lore shows. */
	private static GuiElementBuilder hideAttributes(GuiElementBuilder b) {
		return b.setComponent(DataComponents.TOOLTIP_DISPLAY,
			TooltipDisplay.DEFAULT.withHidden(DataComponents.ATTRIBUTE_MODIFIERS, true));
	}

	public void refresh() {
		XpCurve curve = SkillService.curve();
		int max = curve.maxLevel();
		var filler = new GuiElementBuilder(Items.STAINED_GLASS_PANE.gray()).setName(Component.empty()).hideTooltip();
		for (int i = 0; i < SIZE; i++) setSlot(i, filler);

		int total = 0;
		for (Skill skill : Skill.values()) {
			int level = SkillService.level(subject, skill);
			total += level;
			setSlot(slotOf(skill), skillIcon(skill, level, SkillService.progress(subject).xp(skill), curve));
		}
		GuiElementBuilder book = new GuiElementBuilder(Items.BOOK)
			.setName(plain(SkillsText.totalLine(total, max * Skill.values().length), ChatFormatting.GOLD));
		for (Skill skill : Skill.values()) {
			book.addLoreLine(plain(skill.displayName() + ": " + SkillService.level(subject, skill), ChatFormatting.GRAY));
		}
		setSlot(TOTAL_SLOT, book);
		if (subject == player) {
			setSlot(POPUPS_SLOT, popupsButton());
		}
	}

	private static GuiElementBuilder skillIcon(Skill skill, int level, long xp, XpCurve curve) {
		int max = curve.maxLevel();
		boolean maxed = level >= max;
		double progress = maxed ? 1.0 : curve.progressToNext(xp);
		GuiElementBuilder b = new GuiElementBuilder(iconOf(skill))
			.setName(plain(skill.displayName(), ChatFormatting.GOLD))
			.addLoreLine(plain(SkillsText.levelLine(level, max), ChatFormatting.YELLOW))
			.addLoreLine(plain(SkillsText.xpLine(xp), ChatFormatting.GRAY))
			.addLoreLine(plain(SkillsText.nextLine(curve.xpToNext(xp), maxed), ChatFormatting.GRAY))
			.addLoreLine(Component.empty().withStyle(Style.EMPTY.withItalic(false))
				.append(plain(SkillsText.barFilled(progress), ChatFormatting.GREEN))
				.append(plain(SkillsText.barEmpty(progress), ChatFormatting.DARK_GRAY))
				.append(plain(" " + SkillsText.percent(progress), ChatFormatting.GRAY)));
		List<Component> now = SkillService.bonusLines(skill, level);
		if (!now.isEmpty()) {
			b.addLoreLine(Component.empty());
			b.addLoreLine(plain("Bonuses:", ChatFormatting.AQUA));
			for (Component c : now) b.addLoreLine(c);
		}
		if (!maxed) {
			List<Component> next = SkillService.bonusLines(skill, level + 1);
			if (!next.isEmpty()) {
				b.addLoreLine(Component.empty());
				b.addLoreLine(plain("Next level:", ChatFormatting.AQUA));
				for (Component c : next) b.addLoreLine(c);
			}
		}
		return hideAttributes(b);
	}

	private GuiElementBuilder popupsButton() {
		boolean on = SkillService.popupsEnabled(player);
		return new GuiElementBuilder(on ? Items.DYE.lime() : Items.DYE.gray())
			.setName(plain("XP popups: " + (on ? "ON" : "OFF"), on ? ChatFormatting.GREEN : ChatFormatting.GRAY))
			.addLoreLine(plain("Action bar message when you gain XP", ChatFormatting.GRAY))
			.addLoreLine(plain("Click to turn " + (on ? "off" : "on"), ChatFormatting.YELLOW))
			.setCallback((index, type, action, gui) -> {
				if (!isPress(type)) return;
				SkillService.setPopups(player, !SkillService.popupsEnabled(player));
				SkillService.playSoundTo(player, SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, 1.0f);
				refresh();
			});
	}

	/** A single left or right click (a controller's confirm button arrives as a left click); not drags or number keys. */
	static boolean isPress(ClickType type) {
		return (type.isLeft || type.isRight) && !type.isDragging && !type.numKey;
	}

	@Override
	public void onTick() {
		if (++ticks % REFRESH_TICKS == 0) refresh();
	}
}
