package com.trickfire.gravecurios;

import java.util.Optional;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/** One occupied Curios slot as it was at the moment of death. */
public record CurioSlotSnapshot(String identifier, int index, boolean cosmetic, ItemStack stack) {

	public CompoundTag save(HolderLookup.Provider registries) {
		CompoundTag tag = new CompoundTag();
		tag.putString("identifier", identifier);
		tag.putInt("index", index);
		if (cosmetic) {
			tag.putBoolean("cosmetic", true);
		}
		tag.put("stack", stack.save(registries));
		return tag;
	}

	public static Optional<CurioSlotSnapshot> load(HolderLookup.Provider registries, CompoundTag tag) {
		String identifier = tag.getString("identifier");
		if (identifier.isEmpty()) {
			return Optional.empty();
		}
		return ItemStack.parse(registries, tag.getCompound("stack"))
				.map(stack -> new CurioSlotSnapshot(identifier, tag.getInt("index"), tag.getBoolean("cosmetic"), stack));
	}
}
