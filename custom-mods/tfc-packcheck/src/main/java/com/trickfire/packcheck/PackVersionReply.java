package com.trickfire.packcheck;

import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client to server, during configuration: the pack version this client is running. */
record PackVersionReply(String version) implements CustomPacketPayload {

	static final Type<PackVersionReply> TYPE = new Type<>(
			ResourceLocation.fromNamespaceAndPath(PackCheckMod.ID, "version_reply"));

	static final StreamCodec<ByteBuf, PackVersionReply> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, PackVersionReply::version, PackVersionReply::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
