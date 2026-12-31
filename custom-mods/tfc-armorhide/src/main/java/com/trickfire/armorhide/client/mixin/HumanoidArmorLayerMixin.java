package com.trickfire.armorhide.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.trickfire.armorhide.client.ClientSettings;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/**
 * Drops the four vanilla armor pieces a player has asked to have hidden.
 *
 * <p>{@code renderArmorPiece} is where the layer does the work, once per slot,
 * so one injection covers helmet, chestplate, leggings and boots and nothing
 * has to be unpicked per slot. It is also early enough that the dyed layer, the
 * trim and the glint all go with the piece rather than being left behind.
 *
 * <p>The six float parameters are NeoForge's additions for animated armor
 * models, which is why the descriptor is spelled out: vanilla keeps a
 * deprecated six-argument overload of the same name alongside this one.
 */
@Mixin(HumanoidArmorLayer.class)
public class HumanoidArmorLayerMixin {

	@Inject(method = "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;FFFFFF)V", at = @At("HEAD"), cancellable = true)
	private void tfc_armorhide$skipHiddenPiece(PoseStack poseStack, MultiBufferSource bufferSource, LivingEntity entity,
			EquipmentSlot slot, int packedLight, HumanoidModel<?> model, float limbSwing, float limbSwingAmount,
			float partialTick, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
		if (!ClientSettings.forPlayer(entity).showsArmor(slot)) {
			ci.cancel();
		}
	}
}
