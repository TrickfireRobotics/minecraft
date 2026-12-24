package com.trickfire.gravecurios;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.core.NonNullList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

/** Puts a remembered Curios loadout back on, pulling the items out of what the grave just returned. */
public final class CurioRestorer {

	private CurioRestorer() {
	}

	/**
	 * @param returned the stacks the grave could not fit into the inventory and is about
	 *                 to drop on the ground. Anything taken from here is removed, so a
	 *                 curio goes straight back on rather than bouncing off a full pack.
	 */
	public static void restore(Player player, UUID deathId, NonNullList<ItemStack> returned) {
		if (!(player instanceof ServerPlayer serverPlayer)) {
			return;
		}
		MinecraftServer server = serverPlayer.getServer();
		if (server == null) {
			return;
		}

		List<CurioSlotSnapshot> loadout = CurioLoadoutStore.get(server).take(deathId);
		if (loadout == null || loadout.isEmpty()) {
			return;
		}

		ICuriosItemHandler inventory = CuriosApi.getCuriosInventory(player).orElse(null);
		if (inventory == null) {
			return;
		}

		// First pass wants the item back exactly as it went in. The second accepts any
		// stack of the same item, in case something rewrote its components between the
		// snapshot and the grave, so a one-of-a-kind curio still finds its own slot
		// before a plainer match can take it.
		List<CurioSlotSnapshot> missing = new ArrayList<>(loadout);
		missing.removeIf(slot -> equip(player, inventory, slot, returned, true));
		missing.removeIf(slot -> equip(player, inventory, slot, returned, false));

		GraveCuriosMod.LOG.debug("Re-equipped {} of {} curios for {}",
				loadout.size() - missing.size(), loadout.size(), player.getGameProfile().getName());
	}

	private static boolean equip(Player player, ICuriosItemHandler inventory, CurioSlotSnapshot slot,
			NonNullList<ItemStack> returned, boolean exact) {
		ICurioStacksHandler handler = inventory.getStacksHandler(slot.identifier()).orElse(null);
		if (handler == null) {
			return false;
		}

		IDynamicStackHandler stacks = slot.cosmetic() ? handler.getCosmeticStacks() : handler.getStacks();
		if (stacks == null || slot.index() >= stacks.getSlots()) {
			// the slot type shrank, or cosmetics got turned off, since the player died
			return false;
		}
		if (!stacks.getStackInSlot(slot.index()).isEmpty()) {
			// something is already there, usually the very curio that was kept on death
			return false;
		}
		if (!slot.cosmetic() && !inventory.isSlotActive(slot.identifier(), slot.index())) {
			return false;
		}

		ItemStack stack = take(slot.stack(), returned, player, exact);
		if (stack.isEmpty()) {
			// never made it into this grave: destroyed on death, or already picked up
			return false;
		}

		if (!slot.cosmetic() && !CuriosApi.isStackValid(context(player, handler, slot), stack)) {
			giveBack(player, returned, stack);
			return false;
		}

		if (slot.cosmetic()) {
			stacks.setStackInSlot(slot.index(), stack);
		} else {
			inventory.setEquippedCurio(slot.identifier(), slot.index(), stack);
		}
		return true;
	}

	private static SlotContext context(Player player, ICurioStacksHandler handler, CurioSlotSnapshot slot) {
		NonNullList<Boolean> renders = handler.getRenders();
		boolean visible = slot.index() < renders.size() ? renders.get(slot.index()) : handler.isVisible();
		return new SlotContext(slot.identifier(), player, slot.index(), slot.cosmetic(), visible);
	}

	/** Pulls one matching stack out of the grave's leftovers, then out of the main inventory. */
	private static ItemStack take(ItemStack wanted, NonNullList<ItemStack> returned, Player player, boolean exact) {
		for (int i = 0; i < returned.size(); i++) {
			ItemStack found = split(returned.get(i), wanted, exact);
			if (!found.isEmpty()) {
				if (returned.get(i).isEmpty()) {
					returned.remove(i);
				}
				return found;
			}
		}

		// main inventory only, so a curio back slot cannot steal the elytra off your chest
		NonNullList<ItemStack> items = player.getInventory().items;
		for (int i = 0; i < items.size(); i++) {
			ItemStack found = split(items.get(i), wanted, exact);
			if (!found.isEmpty()) {
				if (items.get(i).isEmpty()) {
					items.set(i, ItemStack.EMPTY);
				}
				return found;
			}
		}

		return ItemStack.EMPTY;
	}

	private static ItemStack split(ItemStack candidate, ItemStack wanted, boolean exact) {
		if (candidate.isEmpty()) {
			return ItemStack.EMPTY;
		}
		boolean match = exact
				? ItemStack.isSameItemSameComponents(candidate, wanted)
				: ItemStack.isSameItem(candidate, wanted);
		return match ? candidate.split(wanted.getCount()) : ItemStack.EMPTY;
	}

	private static void giveBack(Player player, NonNullList<ItemStack> returned, ItemStack stack) {
		if (!player.getInventory().add(stack)) {
			returned.add(stack);
		}
	}
}
