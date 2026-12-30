package com.trickfire.chestbridge.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import de.zannagh.armorhider.client.common.SlotModification;
import de.zannagh.armorhider.util.PlayerNameUtil;
import dev.mayaqq.estrogen.client.features.boobs.Boob;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Stops Estrogen from painting the chest feature in a chestplate Armor Hider
 * has already hidden.
 *
 * <p>Estrogen draws its own chest piece over the feature so a chestplate reads
 * as worn rather than clipped through, and it picks the texture and the dye
 * colour off the equipped stack. Armor Hider hides the chestplate in the
 * humanoid armor layer, which Estrogen's feature layer never goes through, so
 * the two together leave the chest piece as the only part of a hidden
 * chestplate still on screen, in its dye colour.
 *
 * <p>{@code shouldShowArmor} is the one gate every part of that goes through:
 * the armor model, its trim, and the skin pass that Estrogen skips while an
 * armor texture covers it. Turning it off for a hidden chestplate therefore
 * takes the chest piece and the trim away and brings the bare feature back,
 * rather than leaving a hole where the armor was.
 *
 * <p>The answer comes from Armor Hider's own slot resolution, so a chestplate
 * excluded from hiding, another player with hiding switched off for them, or a
 * combat fade all keep the chest piece exactly as long as they keep the
 * chestplate. Only a chestplate that Armor Hider is drawing nothing of at all
 * counts as hidden. A partly transparent one is left alone, because Estrogen
 * renders the chest piece through a cutout render type that has no alpha to
 * fade.
 *
 * <p>Physics follow for free. Estrogen's {@code physicsCheck} asks
 * {@code shouldShowArmor} whether to let the plated-armor item tags hold the
 * feature still, so a hidden chestplate now moves like no chestplate, which is
 * what Armor Hider does for Wildfire's gender mod in
 * {@code GenderPhysicsRelaxation}.
 */
@Mixin(value = Boob.class, remap = false)
public class BoobMixin {

	@Inject(method = "shouldShowArmor", at = @At("HEAD"), cancellable = true, remap = false)
	private static void tfc_chestbridge$hideArmorWithChestplate(Player player, CallbackInfoReturnable<Boolean> cir) {
		String playerName = PlayerNameUtil.getPlayerName(player);
		if (playerName == null || playerName.isBlank()) {
			return;
		}

		ItemStack chestplate = player.getItemBySlot(EquipmentSlot.CHEST);
		if (SlotModification.of(playerName, EquipmentSlot.CHEST, chestplate).shouldHide()) {
			cir.setReturnValue(false);
		}
	}
}
