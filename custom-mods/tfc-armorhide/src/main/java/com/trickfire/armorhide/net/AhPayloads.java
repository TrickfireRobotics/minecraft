package com.trickfire.armorhide.net;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.trickfire.armorhide.ArmorHideMod;
import com.trickfire.armorhide.HideSettings;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * The two payloads the mod sends. Both are registered as optional, so a client
 * without the mod still joins a server that has it and the other way round.
 */
public final class AhPayloads {

	private AhPayloads() {
	}

	/** Client telling the server what it wants others to see. */
	public record MySettings(HideSettings settings) implements CustomPacketPayload {

		public static final CustomPacketPayload.Type<MySettings> TYPE = new CustomPacketPayload.Type<>(
				ResourceLocation.fromNamespaceAndPath(ArmorHideMod.ID, "my_settings"));

		public static final StreamCodec<RegistryFriendlyByteBuf, MySettings> STREAM_CODEC = StreamCodec.composite(
				HideSettings.STREAM_CODEC, MySettings::settings, MySettings::new);

		@Override
		public CustomPacketPayload.Type<MySettings> type() {
			return TYPE;
		}
	}

	/**
	 * Server handing out everyone's settings. Sent in full to a joining player
	 * and as a single entry when someone changes theirs. An entry missing from a
	 * full update is a player without the mod, whom the receiver draws with its
	 * own settings.
	 */
	public record Everyone(Map<UUID, HideSettings> settings, boolean full) implements CustomPacketPayload {

		public static final CustomPacketPayload.Type<Everyone> TYPE = new CustomPacketPayload.Type<>(
				ResourceLocation.fromNamespaceAndPath(ArmorHideMod.ID, "everyone"));

		private static final StreamCodec<RegistryFriendlyByteBuf, Map<UUID, HideSettings>> MAP_CODEC = ByteBufCodecs
				.map(HashMap::new, UUIDStreamCodec.INSTANCE, HideSettings.STREAM_CODEC, ArmorHideMod.MAX_TRACKED_PLAYERS);

		public static final StreamCodec<RegistryFriendlyByteBuf, Everyone> STREAM_CODEC = StreamCodec.composite(
				MAP_CODEC, Everyone::settings,
				ByteBufCodecs.BOOL, Everyone::full,
				Everyone::new);

		@Override
		public CustomPacketPayload.Type<Everyone> type() {
			return TYPE;
		}
	}

	/** Server telling clients a player is gone, so their entry can be dropped. */
	public record Forget(UUID player) implements CustomPacketPayload {

		public static final CustomPacketPayload.Type<Forget> TYPE = new CustomPacketPayload.Type<>(
				ResourceLocation.fromNamespaceAndPath(ArmorHideMod.ID, "forget"));

		public static final StreamCodec<RegistryFriendlyByteBuf, Forget> STREAM_CODEC = StreamCodec.composite(
				UUIDStreamCodec.INSTANCE, Forget::player, Forget::new);

		@Override
		public CustomPacketPayload.Type<Forget> type() {
			return TYPE;
		}
	}

	/** ByteBufCodecs has no UUID codec for a map key, so here is one. */
	private static final class UUIDStreamCodec implements StreamCodec<RegistryFriendlyByteBuf, UUID> {

		static final UUIDStreamCodec INSTANCE = new UUIDStreamCodec();

		@Override
		public UUID decode(RegistryFriendlyByteBuf buf) {
			return new UUID(buf.readLong(), buf.readLong());
		}

		@Override
		public void encode(RegistryFriendlyByteBuf buf, UUID value) {
			buf.writeLong(value.getMostSignificantBits());
			buf.writeLong(value.getLeastSignificantBits());
		}
	}
}
