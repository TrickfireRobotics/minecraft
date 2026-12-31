package com.trickfire.armorhide.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.trickfire.armorhide.client.ClientSettings;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Drops the elytra wings for a player who has asked to have them hidden.
 *
 * <p>Separate from the chestplate on purpose. The elytra sits in the same slot
 * but is a different thing to look at, and the default here keeps wings on
 * while the chestplate goes.
 */
@Mixin(ElytraLayer.class)
public class ElytraLayerMixin {

	// Spelled out because the generic bound leaves a synthetic bridge taking an
	// Entity alongside the real method, and a name-only match would hit both.
	@Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V", at = @At("HEAD"), cancellable = true)
	private void tfc_armorhide$skipHiddenElytra(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
			LivingEntity entity, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
			float netHeadYaw, float headPitch, CallbackInfo ci) {
		if (!ClientSettings.forPlayer(entity).elytra()) {
			ci.cancel();
		}
	}
}
