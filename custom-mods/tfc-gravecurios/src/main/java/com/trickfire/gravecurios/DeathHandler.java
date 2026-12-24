package com.trickfire.gravecurios;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import de.maxhenkel.gravestone.corelib.death.PlayerDeathEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

/**
 * Remembers where a player's Curios were sitting when they died.
 *
 * <p>Curios drops its items during {@code LivingDropsEvent} and empties the slots as it
 * goes, and Gravestone's own {@link PlayerDeathEvent} is fired from inside that same
 * event, so by then there is nothing left to read. The snapshot therefore has to be
 * taken a step earlier, on {@code LivingDeathEvent}, and parked until Gravestone hands
 * us the death id to file it under.
 */
public final class DeathHandler {

	private static final Map<UUID, List<CurioSlotSnapshot>> PENDING = new HashMap<>();

	private DeathHandler() {
	}

	@SubscribeEvent
	public static void onDeath(LivingDeathEvent event) {
		if (!(event.getEntity() instanceof ServerPlayer player)) {
			return;
		}
		List<CurioSlotSnapshot> loadout = snapshot(player);
		if (loadout.isEmpty()) {
			PENDING.remove(player.getUUID());
		} else {
			PENDING.put(player.getUUID(), loadout);
		}
	}

	@SubscribeEvent
	public static void onGraveFilled(PlayerDeathEvent event) {
		List<CurioSlotSnapshot> loadout = PENDING.remove(event.getPlayer().getUUID());
		if (loadout == null) {
			return;
		}
		CurioLoadoutStore.get(event.getPlayer().server).put(event.getDeath().getId(), loadout);
	}

	@SubscribeEvent
	public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
		// no grave was made for that death, so nothing will ever come to collect it
		PENDING.remove(event.getEntity().getUUID());
	}

	private static List<CurioSlotSnapshot> snapshot(ServerPlayer player) {
		List<CurioSlotSnapshot> loadout = new ArrayList<>();

		CuriosApi.getCuriosInventory(player).ifPresent(inventory ->
				inventory.getCurios().forEach((identifier, handler) -> {
					collect(loadout, identifier, handler.getStacks(), false);
					if (handler.hasCosmetic()) {
						collect(loadout, identifier, handler.getCosmeticStacks(), true);
					}
				}));

		return loadout;
	}

	private static void collect(List<CurioSlotSnapshot> loadout, String identifier,
			IDynamicStackHandler stacks, boolean cosmetic) {
		if (stacks == null) {
			return;
		}
		for (int i = 0; i < stacks.getSlots(); i++) {
			ItemStack stack = stacks.getStackInSlot(i);
			if (!stack.isEmpty()) {
				loadout.add(new CurioSlotSnapshot(identifier, i, cosmetic, stack.copy()));
			}
		}
	}
}
