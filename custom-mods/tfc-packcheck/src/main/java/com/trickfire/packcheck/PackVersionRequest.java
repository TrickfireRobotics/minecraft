package com.trickfire.packcheck;

import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server to client, during configuration: this is my pack version, what is yours? */
record PackVersionRequest(String version) implements CustomPacketPayload {

	static final Type<PackVersionRequest> TYPE = new Type<>(
			ResourceLocation.fromNamespaceAndPath(PackCheckMod.ID, "version_request"));

	static final StreamCodec<ByteBuf, PackVersionRequest> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, PackVersionRequest::version, PackVersionRequest::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
