package com.trickfire.sortbridge.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.anti_ad.mc.ipnext.config.GuiSettings;

import com.trickfire.sortbridge.SortBridge;

import net.minecraft.world.inventory.AbstractContainerMenu;

@Mixin(targets = "org.anti_ad.mc.ipnext.inventory.GeneralInventoryActions", remap = false)
public class GeneralInventoryActionsMixin {

	@Inject(method = "doSort(Lnet/minecraft/world/inventory/AbstractContainerMenu;ZZ)V", at = @At("HEAD"), cancellable = true, remap = false)
	private void tfc_sortbridge$doSort(AbstractContainerMenu menu, boolean gui, boolean forcePlayer, CallbackInfo ci) {
		if (SortBridge.divertSort(menu, forcePlayer, GuiSettings.INSTANCE.getREGULAR_SORT_ORDER().getValue())) {
			ci.cancel();
		}
	}

	// rows and columns both come out as one flat sort, the storage has no
	// grouping of its own to offer
	@Inject(method = "doSortInRows(Lnet/minecraft/world/inventory/AbstractContainerMenu;ZZ)V", at = @At("HEAD"), cancellable = true, remap = false)
	private void tfc_sortbridge$doSortInRows(AbstractContainerMenu menu, boolean gui, boolean forcePlayer, CallbackInfo ci) {
		if (SortBridge.divertSort(menu, forcePlayer, GuiSettings.INSTANCE.getIN_ROWS_SORT_ORDER().getValue())) {
			ci.cancel();
		}
	}

	@Inject(method = "doSortInColumns(Lnet/minecraft/world/inventory/AbstractContainerMenu;ZZ)V", at = @At("HEAD"), cancellable = true, remap = false)
	private void tfc_sortbridge$doSortInColumns(AbstractContainerMenu menu, boolean gui, boolean forcePlayer, CallbackInfo ci) {
		if (SortBridge.divertSort(menu, forcePlayer, GuiSettings.INSTANCE.getIN_COLUMNS_SORT_ORDER().getValue())) {
			ci.cancel();
		}
	}

	// the no argument doMoveMatch() picks a direction and calls this one, so
	// both the keys and the buttons come through here
	@Inject(method = "doMoveMatch(ZZ)V", at = @At("HEAD"), cancellable = true, remap = false)
	private void tfc_sortbridge$doMoveMatch(boolean toPlayer, boolean gui, CallbackInfo ci) {
		if (SortBridge.divertMove(toPlayer)) {
			ci.cancel();
		}
	}
}
