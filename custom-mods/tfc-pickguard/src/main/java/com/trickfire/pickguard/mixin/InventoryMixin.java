package com.trickfire.pickguard.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.trickfire.pickguard.PickGuard;

import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The one method both pick-block paths go through, {@code setPickedItem} in
 * creative and {@code pickSlot} on the server for everyone else, and nothing
 * else in the game calls it. Both sides need this mod for the two to agree on
 * where the item lands.
 */
@Mixin(Inventory.class)
public abstract class InventoryMixin {

	@Shadow
	public int selected;

	@Shadow
	@Final
	public NonNullList<ItemStack> items;

	@Shadow
	@Final
	public Player player;

	@Inject(method = "getSuitableHotbarSlot", at = @At("HEAD"), cancellable = true)
	private void tfc_pickguard$getSuitableHotbarSlot(CallbackInfoReturnable<Integer> cir) {
		cir.setReturnValue(PickGuard.suitableHotbarSlot(this.items, this.selected, this.player));
	}
}
