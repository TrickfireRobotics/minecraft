package com.trickfire.armorhide.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.trickfire.armorhide.client.gui.ArmorHideScreen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.options.SkinCustomizationScreen;
import net.minecraft.network.chat.Component;

/**
 * Puts the armor toggles where the rest of "what my character looks like"
 * already lives, as one more row at the bottom of Skin Customization.
 *
 * <p>A row that opens its own screen rather than five rows inline, because the
 * preview needs the room, and reading the effect off a model beats reading it
 * off five words.
 *
 * <p>Extending {@code OptionsSubScreen} is what makes {@code this.list}
 * reachable without shadowing it: the field is declared there and inherited by
 * the target. The constructor is only here to satisfy the compiler, Mixin never
 * merges it.
 */
@Mixin(SkinCustomizationScreen.class)
public abstract class SkinCustomizationScreenMixin extends OptionsSubScreen {

	private SkinCustomizationScreenMixin(Screen lastScreen, Options options, Component title) {
		super(lastScreen, options, title);
	}

	@Inject(method = "addOptions", at = @At("RETURN"))
	private void tfc_armorhide$addArmorRow(CallbackInfo ci) {
		if (this.list == null) {
			return;
		}

		Screen self = (Screen) (Object) this;
		this.list.addSmall(
				Button.builder(
						Component.translatable("tfc_armorhide.button"),
						button -> Minecraft.getInstance().setScreen(new ArmorHideScreen(self)))
						.build(),
				null);
	}
}
