package com.trickfire.armorhide.net;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.trickfire.armorhide.HideSettings;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

/**
 * The server half, which is only a relay. It holds what each player last sent
 * for as long as they are connected and passes changes on to everyone else.
 *
 * <p>Nothing is written to disk. A client sends its settings every time it
 * joins, so the map rebuilds itself on every connect and there is no stale copy
 * to go out of step with what a player actually has set, which is the failure
 * this mod exists to avoid.
 */
public final class ServerSettings {

	private static final Map<UUID, HideSettings> SETTINGS = new ConcurrentHashMap<>();

	private ServerSettings() {
	}

	public static void register() {
		NeoForge.EVENT_BUS.addListener(ServerSettings::onPlayerJoin);
		NeoForge.EVENT_BUS.addListener(ServerSettings::onPlayerLeave);
		NeoForge.EVENT_BUS.addListener(ServerSettings::onServerStopped);
	}

	/** A client telling us how it wants to be drawn. */
	public static void onMySettings(AhPayloads.MySettings payload, IPayloadContext context) {
		context.enqueueWork(() -> {
			if (!(context.player() instanceof ServerPlayer sender)) {
				return;
			}

			HideSettings settings = payload.settings();
			HideSettings previous = SETTINGS.put(sender.getUUID(), settings);
			if (settings.equals(previous)) {
				return;
			}

			AhPayloads.Everyone update = new AhPayloads.Everyone(Map.of(sender.getUUID(), settings), false);
			for (ServerPlayer player : sender.server.getPlayerList().getPlayers()) {
				if (player != sender) {
					sendIfSupported(player, update, AhPayloads.Everyone.TYPE.id());
				}
			}
		});
	}

	private static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
		if (!(event.getEntity() instanceof ServerPlayer joining)) {
			return;
		}

		// The joiner's own entry is not in here yet, since their client sends
		// after login. They do not need it: a client always draws itself from
		// its own settings.
		sendIfSupported(joining, new AhPayloads.Everyone(Map.copyOf(SETTINGS), true), AhPayloads.Everyone.TYPE.id());
	}

	private static void onPlayerLeave(PlayerEvent.PlayerLoggedOutEvent event) {
		if (!(event.getEntity() instanceof ServerPlayer leaving)) {
			return;
		}

		if (SETTINGS.remove(leaving.getUUID()) == null) {
			return;
		}

		AhPayloads.Forget forget = new AhPayloads.Forget(leaving.getUUID());
		for (ServerPlayer player : leaving.server.getPlayerList().getPlayers()) {
			if (player != leaving) {
				sendIfSupported(player, forget, AhPayloads.Forget.TYPE.id());
			}
		}
	}

	private static void onServerStopped(ServerStoppedEvent event) {
		SETTINGS.clear();
	}

	/**
	 * Sending an optional payload down a connection that never negotiated the
	 * channel throws, so every send is asked first. This is the normal case,
	 * not an edge one: it is every player who does not have the mod.
	 */
	private static void sendIfSupported(ServerPlayer player, net.minecraft.network.protocol.common.custom.CustomPacketPayload payload,
			ResourceLocation id) {
		if (NetworkRegistry.hasChannel(player.connection, id)) {
			PacketDistributor.sendToPlayer(player, payload);
		}
	}
}
