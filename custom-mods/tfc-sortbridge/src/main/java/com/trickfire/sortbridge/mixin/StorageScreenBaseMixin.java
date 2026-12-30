package com.trickfire.sortbridge.mixin;

import org.anti_ad.mc.ipnext.config.GuiSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;

/**
 * Drops the storage's own transfer buttons, since IPN draws a move button over
 * the same screen and the two do the same job. The sort and sort-by buttons go
 * with them, but through Sophisticated Core's own config rather than from here:
 * {@code sortButtonsPosition = HIDDEN} in {@code sophisticatedcore-client.toml}.
 */
@Mixin(value = StorageScreenBase.class, remap = false)
public class StorageScreenBaseMixin {

	@Inject(method = "addTransferButtons", at = @At("HEAD"), cancellable = true, remap = false)
	private void tfc_sortbridge$addTransferButtons(CallbackInfo ci) {
		GuiSettings settings = GuiSettings.INSTANCE;
		boolean ipnHasIt = settings.getENABLE_INVENTORY_BUTTONS().getBooleanValue()
				&& settings.getINVENTORY_OVERLAY_BUTTONS_VISIBLE().getBooleanValue()
				&& settings.getSHOW_MOVE_ALL_BUTTON().getBooleanValue();
		if (ipnHasIt) {
			ci.cancel();
		}
	}
}
