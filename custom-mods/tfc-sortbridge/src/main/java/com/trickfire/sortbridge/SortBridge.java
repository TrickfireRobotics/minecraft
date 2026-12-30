package com.trickfire.sortbridge;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.anti_ad.mc.ipn.api.access.IPN;
import org.anti_ad.mc.ipnext.config.ModSettings;
import org.anti_ad.mc.ipnext.integration.HintsManagerNG;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.common.gui.SortBy;
import net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase;

/**
 * Takes sorting and bulk moving of a Sophisticated storage off Inventory
 * Profiles Next whenever the storage holds more than a vanilla stack per slot.
 *
 * <p>IPN plans both client side and then replays the plan as container clicks,
 * and its planner has one max stack size per item type, taken from the item
 * rather than from the slot it sits in. A stack upgrade breaks that assumption
 * and the plan stops matching what the server does with the clicks. A sort
 * drops everything past the last slot, and a move thinks the cursor can only
 * carry 64 and only tops a slot up to 64, so the first time the server puts
 * more in than that, every click after it lands somewhere unintended.
 *
 * <p>Only the planning is wrong, not the intent, so moves keep IPN's choice of
 * which slots and which items and give up only the click plan: a shift click
 * per source slot, resolved server side against the real limits. Sorting has no
 * such primitive to fall back on, so it goes to the storage's own sort, which
 * also runs server side and knows its own no-sort and memory slots.
 */
public final class SortBridge {

	private static final int HOTBAR_SIZE = 9;

	private SortBridge() {
	}

	/**
	 * @param sortOrder the IPN sorting method behind the key or button that
	 *                  asked for this sort, a {@code SortingMethodIndividual}
	 * @return true if the sort was handled here and IPN should stand down
	 */
	public static boolean divertSort(AbstractContainerMenu menu, boolean forcePlayer, Enum<?> sortOrder) {
		if (!(menu instanceof StorageContainerMenuBase<?> storage) || !holdsOversizedStacks(storage)) {
			return false;
		}
		// the player inventory is none of our business, and IPN sorts that
		// instead of the container when asked to or when the mouse is over it
		if (forcePlayer || sortsPlayerSide()) {
			return false;
		}
		applySortBy(storage, sortOrder);
		storage.sort();
		return true;
	}

	/**
	 * Points the storage's own sort at whatever IPN was set to sort by, as near
	 * as its four orders get. Without this the order would be stuck at whatever
	 * the storage's sort-by button was last left on, and that button is hidden
	 * in this pack.
	 */
	private static void applySortBy(StorageContainerMenuBase<?> storage, Enum<?> sortOrder) {
		SortBy sortBy = sortByFor(sortOrder);
		if (sortBy != null && storage.getSortBy() != sortBy) {
			storage.setSortBy(sortBy);
		}
	}

	/**
	 * Matched by name because IPN hands these out as a raw {@code ConfigEnum},
	 * which also means an order it adds later simply will not match and the
	 * storage keeps whatever it had. Null for the orders with nothing close
	 * enough: IPN's own default grouping, raw registry order, counts ascending,
	 * and custom rules.
	 */
	private static SortBy sortByFor(Enum<?> sortOrder) {
		String name = sortOrder.name();
		if (name.equals("GLOBAL")) {
			Enum<?> global = ModSettings.INSTANCE.getSORT_ORDER().getValue();
			return global.name().equals("GLOBAL") ? null : sortByFor(global);
		}
		return switch (name) {
			case "ITEM_NAME" -> SortBy.NAME;
			case "ITEM_ID" -> SortBy.MOD;
			case "ACCUMULATED_COUNT_DESCENDING" -> SortBy.COUNT;
			default -> null;
		};
	}

	/**
	 * @param toPlayer storage to player inventory, rather than the other way
	 * @return true if the move was handled here and IPN should stand down
	 */
	public static boolean divertMove(boolean toPlayer) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null
				|| !(minecraft.player.containerMenu instanceof StorageContainerMenuBase<?> storage)
				|| !holdsOversizedStacks(storage)) {
			return false;
		}

		ModSettings settings = ModSettings.INSTANCE;
		boolean includeHotbar = settings.getINCLUDE_HOTBAR_MODIFIER().isPressing()
				!= settings.getALWAYS_INCLUDE_HOTBAR().getBooleanValue();
		boolean moveAll = settings.getMOVE_ALL_MODIFIER().isPressing()
				!= settings.getALWAYS_MOVE_ALL().getBooleanValue();
		// IPN moves only the hovered item type when the modifier is down, and
		// does the same with whatever is on the cursor when something is
		boolean moveFocusMatch = settings.getMOVE_FOCUS_MACH_MODIFIER().isPressing()
				|| !storage.getCarried().isEmpty();
		boolean ignoreDurability = settings.getIGNORE_DURABILITY().getBooleanValue();

		ItemStack hovered = hoveredStack().copy();
		ItemStack focus = hovered.isEmpty() ? storage.getCarried().copy() : hovered;

		// IPN puts whatever is on the cursor away before it moves anything, and
		// uses the whole of the player inventory for that whatever the
		// include-hotbar modifier says
		depositCursor(storage, toPlayer);

		Predicate<ItemStack> wanted;
		if (moveAll) {
			wanted = stack -> true;
		} else if (moveFocusMatch) {
			if (focus.isEmpty()) {
				return true;
			}
			wanted = stack -> sameType(stack, focus, ignoreDurability);
		} else {
			// plain move match, and IPN's refill variant with it: refill tops up
			// stacks the destination already has without filling its empty
			// slots, and a shift click cannot be told to stop that early
			List<ItemStack> destination = contentsOf(storage, !toPlayer, includeHotbar);
			wanted = stack -> destination.stream().anyMatch(held -> sameType(stack, held, ignoreDurability));
		}

		for (int slotId = 0; slotId < storage.slots.size(); slotId++) {
			Slot slot = storage.getSlot(slotId);
			if (!inArea(storage, slot, slotId, toPlayer, includeHotbar)) {
				continue;
			}
			ItemStack stack = slot.getItem();
			if (!stack.isEmpty() && wanted.test(stack)) {
				click(storage, slotId, ClickType.QUICK_MOVE);
			}
		}
		return true;
	}

	/**
	 * Drops the held stack into the side being moved to, in one click into a
	 * slot that takes all of it. One click needs no plan to be right, which is
	 * why this does not reuse IPN's own cursor cleaning: that walks a cascade of
	 * slots and so runs into the same stack size arithmetic.
	 */
	private static void depositCursor(StorageContainerMenuBase<?> storage, boolean toPlayer) {
		ItemStack carried = storage.getCarried();
		if (carried.isEmpty()) {
			return;
		}
		for (int slotId = 0; slotId < storage.slots.size(); slotId++) {
			Slot slot = storage.getSlot(slotId);
			if (!inArea(storage, slot, slotId, !toPlayer, true) || !slot.mayPlace(carried)) {
				continue;
			}
			ItemStack stack = slot.getItem();
			if (!stack.isEmpty() && !ItemStack.isSameItemSameComponents(stack, carried)) {
				continue;
			}
			int room = slot.getMaxStackSize(carried) - stack.getCount();
			if (room >= carried.getCount()) {
				click(storage, slotId, ClickType.PICKUP);
				return;
			}
		}
	}

	private static List<ItemStack> contentsOf(StorageContainerMenuBase<?> storage, boolean storageSide,
			boolean includeHotbar) {
		List<ItemStack> contents = new ArrayList<>();
		for (int slotId = 0; slotId < storage.slots.size(); slotId++) {
			Slot slot = storage.getSlot(slotId);
			if (!inArea(storage, slot, slotId, storageSide, includeHotbar)) {
				continue;
			}
			ItemStack stack = slot.getItem();
			if (!stack.isEmpty()) {
				contents.add(stack.copy());
			}
		}
		return contents;
	}

	/**
	 * The same areas IPN moves between: the storage's own slots on one side,
	 * and on the other the player's inventory, the hotbar and offhand only when
	 * asked for, armour never, and nothing IPN has locked.
	 */
	private static boolean inArea(StorageContainerMenuBase<?> storage, Slot slot, int slotId, boolean storageSide,
			boolean includeHotbar) {
		if (storageSide) {
			return storage.isStorageInventorySlot(slotId);
		}
		if (!(slot.container instanceof Inventory)) {
			return false;
		}
		int invSlot = slot.getContainerSlot();
		if (invSlot >= Inventory.INVENTORY_SIZE && invSlot != Inventory.SLOT_OFFHAND) {
			return false;
		}
		if (!includeHotbar && (invSlot < HOTBAR_SIZE || invSlot == Inventory.SLOT_OFFHAND)) {
			return false;
		}
		return !IPN.getInstance().getLockedSlots().contains(invSlot);
	}

	private static void click(AbstractContainerMenu menu, int slotId, ClickType type) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.gameMode == null || minecraft.player == null) {
			return;
		}
		minecraft.gameMode.handleInventoryMouseClick(menu.containerId, slotId, 0, type, minecraft.player);
	}

	private static boolean sameType(ItemStack stack, ItemStack other, boolean ignoreDurability) {
		if (stack.isEmpty() || !stack.is(other.getItem())) {
			return false;
		}
		if (ignoreDurability && stack.isDamageableItem()) {
			return componentsWithoutDamage(stack).equals(componentsWithoutDamage(other));
		}
		return ItemStack.isSameItemSameComponents(stack, other);
	}

	private static Set<Map.Entry<DataComponentType<?>, Optional<?>>> componentsWithoutDamage(ItemStack stack) {
		return stack.getComponentsPatch().entrySet().stream()
				.filter(entry -> entry.getKey() != DataComponents.DAMAGE)
				.collect(Collectors.toSet());
	}

	private static boolean sortsPlayerSide() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.screen != null && HintsManagerNG.INSTANCE.isPlayerSideOnly(minecraft.screen.getClass())) {
			return true;
		}
		Slot hovered = hoveredSlot();
		return ModSettings.INSTANCE.getSORT_AT_CURSOR().getBooleanValue()
				&& hovered != null && hovered.container instanceof Inventory;
	}

	private static ItemStack hoveredStack() {
		Slot slot = hoveredSlot();
		return slot == null ? ItemStack.EMPTY : slot.getItem();
	}

	private static Slot hoveredSlot() {
		if (Minecraft.getInstance().screen instanceof AbstractContainerScreen<?> screen) {
			return screen.getSlotUnderMouse();
		}
		return null;
	}

	private static boolean holdsOversizedStacks(StorageContainerMenuBase<?> storage) {
		if (storage.getStorageWrapper().getInventoryHandler().getBaseSlotLimit() > Item.DEFAULT_MAX_STACK_SIZE) {
			return true;
		}
		// the base limit comes off the client side copy of the storage, so fall
		// back to what the slots are actually holding
		for (int slotId = 0; slotId < storage.slots.size(); slotId++) {
			if (!storage.isStorageInventorySlot(slotId)) {
				continue;
			}
			ItemStack stack = storage.getSlot(slotId).getItem();
			if (!stack.isEmpty() && stack.getCount() > stack.getMaxStackSize()) {
				return true;
			}
		}
		return false;
	}
}
