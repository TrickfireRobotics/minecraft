package com.trickfire.armorhide.client;

import com.trickfire.armorhide.ArmorHideMod;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = ArmorHideMod.ID, dist = Dist.CLIENT)
public final class ArmorHideClient {

	public ArmorHideClient(IEventBus modBus) {
		ClientSettings.load();
		NeoForge.EVENT_BUS.addListener(ArmorHideClient::onLoggingIn);
		NeoForge.EVENT_BUS.addListener(ArmorHideClient::onLoggingOut);
	}

	private static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
		ClientSettings.sendMine();
	}

	private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
		// Another server's players are nothing to do with the next one's.
		ClientSettings.clearRelayed();
	}
}
