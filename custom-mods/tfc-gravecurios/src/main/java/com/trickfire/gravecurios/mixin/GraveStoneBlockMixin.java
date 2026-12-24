package com.trickfire.gravecurios.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.trickfire.gravecurios.CurioRestorer;

import de.maxhenkel.gravestone.blocks.GraveStoneBlock;
import de.maxhenkel.gravestone.corelib.death.Death;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Every way Gravestone hands a death back to a player funnels through
 * {@code fillPlayerInventory}: breaking the grave, sneaking on it, and
 * {@code /gravestone restore}. Hooking the one method covers all three.
 */
@Mixin(value = GraveStoneBlock.class, remap = false)
public class GraveStoneBlockMixin {

	@Inject(method = "fillPlayerInventory", at = @At("RETURN"), remap = false, require = 0)
	private void tfc_gravecurios$reequipCurios(Player player, Death death,
			CallbackInfoReturnable<NonNullList<ItemStack>> cir) {
		try {
			CurioRestorer.restore(player, death.getId(), cir.getReturnValue());
		} catch (Throwable t) {
			com.trickfire.gravecurios.GraveCuriosMod.LOG.error("Failed to re-equip curios from a grave", t);
		}
	}
}
