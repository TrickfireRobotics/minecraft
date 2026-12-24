package com.trickfire.gravecurios;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Curios loadouts waiting to be handed back, keyed by the gravestone death id.
 * Lives on the overworld because a grave outlives the session it was made in
 * and anyone, not just its owner, can be the one who breaks it.
 */
public final class CurioLoadoutStore extends SavedData {

	private static final String NAME = "tfc_gravecurios_loadouts";
	private static final long MAX_AGE = Duration.ofDays(30).toMillis();

	private static final SavedData.Factory<CurioLoadoutStore> FACTORY =
			new SavedData.Factory<>(CurioLoadoutStore::new, CurioLoadoutStore::load, null);

	private final Map<UUID, Loadout> loadouts = new HashMap<>();

	private record Loadout(long savedAt, List<CurioSlotSnapshot> slots) {
	}

	public static CurioLoadoutStore get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
	}

	public void put(UUID deathId, List<CurioSlotSnapshot> slots) {
		loadouts.values().removeIf(loadout -> System.currentTimeMillis() - loadout.savedAt() > MAX_AGE);
		loadouts.put(deathId, new Loadout(System.currentTimeMillis(), List.copyOf(slots)));
		setDirty();
	}

	@Nullable
	public List<CurioSlotSnapshot> take(UUID deathId) {
		Loadout loadout = loadouts.remove(deathId);
		if (loadout == null) {
			return null;
		}
		setDirty();
		return loadout.slots();
	}

	@Override
	public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
		ListTag entries = new ListTag();
		loadouts.forEach((deathId, loadout) -> {
			ListTag slots = new ListTag();
			for (CurioSlotSnapshot slot : loadout.slots()) {
				slots.add(slot.save(registries));
			}
			CompoundTag entry = new CompoundTag();
			entry.putUUID("death", deathId);
			entry.putLong("saved_at", loadout.savedAt());
			entry.put("slots", slots);
			entries.add(entry);
		});
		tag.put("loadouts", entries);
		return tag;
	}

	private static CurioLoadoutStore load(CompoundTag tag, HolderLookup.Provider registries) {
		CurioLoadoutStore store = new CurioLoadoutStore();
		ListTag entries = tag.getList("loadouts", Tag.TAG_COMPOUND);
		long now = System.currentTimeMillis();

		for (int i = 0; i < entries.size(); i++) {
			CompoundTag entry = entries.getCompound(i);
			if (!entry.hasUUID("death")) {
				continue;
			}
			long savedAt = entry.getLong("saved_at");
			if (now - savedAt > MAX_AGE) {
				continue;
			}

			ListTag slotTags = entry.getList("slots", Tag.TAG_COMPOUND);
			List<CurioSlotSnapshot> slots = new ArrayList<>(slotTags.size());
			for (int j = 0; j < slotTags.size(); j++) {
				CurioSlotSnapshot.load(registries, slotTags.getCompound(j)).ifPresent(slots::add);
			}
			if (!slots.isEmpty()) {
				store.loadouts.put(entry.getUUID("death"), new Loadout(savedAt, List.copyOf(slots)));
			}
		}
		return store;
	}
}
