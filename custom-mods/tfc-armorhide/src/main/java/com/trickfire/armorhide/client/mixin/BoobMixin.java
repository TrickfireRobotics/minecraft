package com.trickfire.armorhide.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.trickfire.armorhide.client.ClientSettings;

import dev.mayaqq.estrogen.client.features.boobs.Boob;
import net.minecraft.world.entity.player.Player;

/**
 * Stops Estrogen painting the chest feature in a chestplate that is hidden.
 *
 * <p>Estrogen draws its own chest piece over the feature so a chestplate reads
 * as worn rather than clipped through, taking the texture, dye colour and trim
 * off the equipped stack. It has no idea the chestplate is not being drawn, so
 * without this the chest piece is the only part of a hidden chestplate still on
 * screen, in its dye colour.
 *
 * <p>{@code shouldShowArmor} is the one gate all of that goes through: the
 * armor model, its trim, and the skin pass Estrogen skips while an armor
 * texture covers it. Turning it off therefore takes the chest piece and the
 * trim away and brings the bare feature back, rather than leaving a hole.
 *
 * <p>Physics follow for free. Estrogen's {@code physicsCheck} asks the same
 * question before letting the plated-armor item tags hold the feature still, so
 * a hidden chestplate moves like no chestplate.
 */
@Mixin(value = Boob.class, remap = false)
public class BoobMixin {

	@Inject(method = "shouldShowArmor", at = @At("HEAD"), cancellable = true, remap = false)
	private static void tfc_armorhide$hideArmorWithChestplate(Player player, CallbackInfoReturnable<Boolean> cir) {
		if (!ClientSettings.forPlayer(player).chestplate()) {
			cir.setReturnValue(false);
		}
	}
}
