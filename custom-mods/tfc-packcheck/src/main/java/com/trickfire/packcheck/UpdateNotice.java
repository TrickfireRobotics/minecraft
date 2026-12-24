package com.trickfire.packcheck;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Puts the update screen in front of the title screen once per launch. The
 * lookup is still in flight while the game loads, so this waits for the title
 * screen and an answer rather than assuming one is there by then.
 */
@EventBusSubscriber(modid = PackCheckMod.ID, value = Dist.CLIENT)
final class UpdateNotice {

	private static boolean shown;

	private UpdateNotice() {
	}

	@SubscribeEvent
	private static void onClientTick(ClientTickEvent.Post event) {
		if (shown) {
			return;
		}

		Minecraft mc = Minecraft.getInstance();
		if (!(mc.screen instanceof TitleScreen) || mc.getOverlay() != null) {
			return;
		}

		Version latest = UpdateCheck.newerThanLocal();
		if (latest == null) {
			return;
		}

		shown = true;
		mc.setScreen(new PackUpdateScreen(mc.screen, PackInfo.local(), latest));
	}
}
