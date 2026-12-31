package com.trickfire.armorhide;

import com.trickfire.armorhide.net.AhPayloads;
import com.trickfire.armorhide.net.ServerSettings;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Hides worn armor on the player model, per slot, by each player's own choice.
 *
 * <p>Both sides are optional. The server is only a relay: it remembers what each
 * player sent and passes it on, so everyone sees everyone the way they asked to
 * be seen. Without the mod on the server nothing is relayed and every client
 * falls back to drawing others by its own settings, which is also what happens
 * for any individual player who does not have it.
 */
@Mod(ArmorHideMod.ID)
public final class ArmorHideMod {

	public static final String ID = "tfc_armorhide";

	/** Ceiling on a relayed player map, so a bad server cannot make us allocate freely. */
	public static final int MAX_TRACKED_PLAYERS = 1024;

	public ArmorHideMod(IEventBus modBus) {
		modBus.addListener(ArmorHideMod::registerPayloads);
		ServerSettings.register();
	}

	private static void registerPayloads(RegisterPayloadHandlersEvent event) {
		// optional() is what lets a mod-less client join a server running this,
		// and a client running it join a server without it.
		PayloadRegistrar registrar = event.registrar("1").optional();

		registrar.playToServer(
				AhPayloads.MySettings.TYPE,
				AhPayloads.MySettings.STREAM_CODEC,
				ServerSettings::onMySettings);

		// Both directions have to be registered on both sides, since the sender
		// needs the type and codec too. The client handlers are reached through
		// a dist check rather than a method reference, so the client class is
		// never resolved on a dedicated server.
		registrar.playToClient(
				AhPayloads.Everyone.TYPE,
				AhPayloads.Everyone.STREAM_CODEC,
				ArmorHideMod::onEveryone);

		registrar.playToClient(
				AhPayloads.Forget.TYPE,
				AhPayloads.Forget.STREAM_CODEC,
				ArmorHideMod::onForget);
	}

	private static void onEveryone(AhPayloads.Everyone payload, IPayloadContext context) {
		if (FMLEnvironment.dist == Dist.CLIENT) {
			com.trickfire.armorhide.client.ClientSettings.acceptRelay(payload);
		}
	}

	private static void onForget(AhPayloads.Forget payload, IPayloadContext context) {
		if (FMLEnvironment.dist == Dist.CLIENT) {
			com.trickfire.armorhide.client.ClientSettings.forget(payload.player());
		}
	}
}
