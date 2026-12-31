package com.trickfire.pickguard;

import java.util.List;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.extensions.IItemExtension;

/**
 * Which hotbar slot pick block is allowed to give up.
 *
 * <p>Vanilla asks one question, is the stack enchanted, which protects a
 * Protection I leather cap and nothing about an unenchanted netherite pickaxe
 * or a wrench. Here the question is what the item is for: tools go last,
 * whether they are enchanted or not, and everything else goes first.
 */
public final class PickGuard {

	/** Replaced only once the hotbar holds nothing else. */
	public static final TagKey<Item> TOOLS = tag("tools");

	/** Tools that rank with the enchanted ones, enchantable or not. */
	public static final TagKey<Item> PRIORITY_TOOLS = tag("priority_tools");

	private static final int HOTBAR_SIZE = 9;

	/**
	 * Whether an item overrides NeoForge's own pick-block hook rather than
	 * inheriting the default, which is the vanilla enchantment check this mod
	 * exists to replace. An override is a mod saying something specific about
	 * its own item, AE2's wireless terminals being the case in this pack, so
	 * it is worth honouring; the inherited default is not.
	 *
	 * <p>Keyed by class, so the lookup happens once per item class rather than
	 * once per pick.
	 */
	private static final ClassValue<Boolean> DECIDES_FOR_ITSELF = new ClassValue<>() {
		@Override
		protected Boolean computeValue(Class<?> type) {
			try {
				return type.getMethod("isNotReplaceableByPickAction", ItemStack.class, Player.class, int.class)
						.getDeclaringClass() != IItemExtension.class;
			} catch (NoSuchMethodException e) {
				return false;
			}
		}
	};

	private PickGuard() {
	}

	/**
	 * The slot pick block should take, scanning from the held slot forward and
	 * wrapping, the way vanilla does. In order of preference: an empty slot,
	 * something that is not a tool, an unenchanted tool, and failing all of
	 * that the slot already held.
	 */
	public static int suitableHotbarSlot(List<ItemStack> items, int selected, Player player) {
		int spare = -1;
		int plainTool = -1;

		for (int i = 0; i < HOTBAR_SIZE; i++) {
			int slot = Math.floorMod(selected + i, HOTBAR_SIZE);
			ItemStack stack = items.get(slot);

			if (stack.isEmpty()) {
				return slot;
			}
			if (ranksWithEnchanted(stack, player, slot)) {
				continue;
			}
			if (stack.is(TOOLS)) {
				if (plainTool == -1 && !stack.isEnchanted()) {
					plainTool = slot;
				}
			} else if (spare == -1) {
				spare = slot;
			}
		}

		if (spare != -1) {
			return spare;
		}
		return plainTool != -1 ? plainTool : selected;
	}

	private static boolean ranksWithEnchanted(ItemStack stack, Player player, int slot) {
		if (stack.is(PRIORITY_TOOLS)) {
			return true;
		}
		return DECIDES_FOR_ITSELF.get(stack.getItem().getClass())
				&& stack.isNotReplaceableByPickAction(player, slot);
	}

	private static TagKey<Item> tag(String path) {
		return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(PickGuardMod.ID, path));
	}
}
