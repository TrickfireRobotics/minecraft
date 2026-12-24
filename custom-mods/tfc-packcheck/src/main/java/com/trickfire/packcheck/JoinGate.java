package com.trickfire.packcheck;

import java.util.function.Consumer;

import javax.annotation.Nullable;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.configuration.ServerConfigurationPacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.network.ConfigurationTask;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.configuration.ICustomConfigurationTask;
import net.neoforged.neoforge.network.event.RegisterConfigurationTasksEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Asks every joining client for its pack version during the configuration
 * phase and turns away anyone whose X.Y does not match the server's, with a
 * message that says so in words rather than as a list of mods.
 */
@EventBusSubscriber(modid = PackCheckMod.ID)
final class JoinGate implements ICustomConfigurationTask {

	static final ConfigurationTask.Type TYPE = new ConfigurationTask.Type(
			ResourceLocation.fromNamespaceAndPath(PackCheckMod.ID, "version_check"));

	private static final Logger LOGGER = LogUtils.getLogger();

	private final ServerConfigurationPacketListener listener;

	private JoinGate(ServerConfigurationPacketListener listener) {
		this.listener = listener;
	}

	@SubscribeEvent
	private static void registerPayloads(RegisterPayloadHandlersEvent event) {
		PayloadRegistrar registrar = event.registrar("1").optional();
		registrar.configurationToClient(PackVersionRequest.TYPE, PackVersionRequest.STREAM_CODEC, JoinGate::onRequest);
		registrar.configurationToServer(PackVersionReply.TYPE, PackVersionReply.STREAM_CODEC, JoinGate::onReply);
	}

	@SubscribeEvent
	private static void registerTask(RegisterConfigurationTasksEvent event) {
		event.register(new JoinGate(event.getListener()));
	}

	@Override
	public ConfigurationTask.Type type() {
		return TYPE;
	}

	@Override
	public void run(Consumer<CustomPacketPayload> sender) {
		PackInfo info = PackInfo.local();

		if (info.version() == null || listener.getConnection().isMemoryConnection()) {
			listener.finishCurrentTask(TYPE);
			return;
		}

		if (!listener.hasChannel(PackVersionRequest.TYPE)) {
			LOGGER.info("Turning away {}: no pack version to ask for", listener.getConnection().getRemoteAddress());
			listener.disconnect(notInstalled(info));
			return;
		}

		sender.accept(new PackVersionRequest(info.version().toString()));
	}

	/** Client side: answer with whatever pack this instance claims to be. */
	private static void onRequest(PackVersionRequest payload, IPayloadContext context) {
		Version local = PackInfo.local().version();

		if (local == null) {
			LOGGER.warn("Server is on pack {} but this instance has no version to report", payload.version());
		} else if (!local.toString().equals(payload.version())) {
			LOGGER.warn("Server is on pack {}, this instance is on {}", payload.version(), local);
		}

		context.reply(new PackVersionReply(local == null ? "unknown" : local.toString()));
	}

	/** Server side: the whole decision happens here, so the reason is ours to write. */
	private static void onReply(PackVersionReply payload, IPayloadContext context) {
		PackInfo info = PackInfo.local();
		Version server = info.version();
		Version client = Version.parse(payload.version());
		String address = String.valueOf(context.connection().getRemoteAddress());

		if (server == null) {
			context.finishCurrentTask(TYPE);
			return;
		}

		if (client == null) {
			LOGGER.warn("{} reported pack version \"{}\", which says nothing, letting them in", address, payload.version());
			context.finishCurrentTask(TYPE);
			return;
		}

		if (server.sameLine(client)) {
			context.finishCurrentTask(TYPE);
			return;
		}

		LOGGER.info("Turning away {}: pack {} against our {}", address, client, server);
		context.disconnect(mismatch(info, server, client));
	}

	private static Component notInstalled(PackInfo info) {
		return lines(
				heading("This server needs " + info.name() + " " + info.version()),
				Component.literal("Your game did not say which pack it is running, so it is either too old to"
						+ " say or not the pack at all."),
				download(info));
	}

	private static Component mismatch(PackInfo info, Version server, Version client) {
		if (client.compareTo(server) < 0) {
			return lines(
					heading("Your copy of " + info.name() + " is out of date"),
					Component.literal("The server is on " + server + ", you are on " + client
							+ ". Update the pack and reconnect."),
					download(info));
		}

		return lines(
				heading("The server has not caught up with your modpack"),
				Component.literal("The server is on " + server + ", you are on " + client
						+ ". Nothing is wrong on your end, the server needs updating."),
				Component.literal("Give whoever runs it a nudge.").withStyle(ChatFormatting.GRAY));
	}

	private static Component heading(String text) {
		return Component.literal(text).withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
	}

	@Nullable
	private static Component download(PackInfo info) {
		String url = info.downloadUrl();
		return url == null ? null : Component.literal(url).withStyle(ChatFormatting.AQUA);
	}

	private static Component lines(@Nullable Component... lines) {
		MutableComponent message = Component.empty();
		boolean first = true;

		for (Component line : lines) {
			if (line == null) {
				continue;
			}
			if (!first) {
				message.append("\n\n");
			}
			message.append(line);
			first = false;
		}

		return message;
	}
}
