package com.trickfire.armorhide;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * One player's choice of which worn things are drawn on them, as five flags.
 * True means shown, which keeps the field names readable at the call site and
 * in the settings screen.
 *
 * <p>These travel between clients, so they are packed into a single byte rather
 * than five. {@link #DEFAULT} is what a player who has never opened the screen
 * sends, and also what stands in for anyone whose settings never arrived.
 */
public record HideSettings(boolean helmet, boolean chestplate, boolean leggings, boolean boots, boolean elytra) {

	public static final HideSettings DEFAULT = new HideSettings(true, false, false, false, true);

	public static final HideSettings ALL_SHOWN = new HideSettings(true, true, true, true, true);

	private static final int BIT_HELMET = 1;
	private static final int BIT_CHESTPLATE = 2;
	private static final int BIT_LEGGINGS = 4;
	private static final int BIT_BOOTS = 8;
	private static final int BIT_ELYTRA = 16;

	public static final StreamCodec<RegistryFriendlyByteBuf, HideSettings> STREAM_CODEC = ByteBufCodecs.BYTE
			.map(HideSettings::unpack, HideSettings::pack)
			.cast();

	public byte pack() {
		int bits = 0;
		if (this.helmet) {
			bits |= BIT_HELMET;
		}
		if (this.chestplate) {
			bits |= BIT_CHESTPLATE;
		}
		if (this.leggings) {
			bits |= BIT_LEGGINGS;
		}
		if (this.boots) {
			bits |= BIT_BOOTS;
		}
		if (this.elytra) {
			bits |= BIT_ELYTRA;
		}
		return (byte) bits;
	}

	public static HideSettings unpack(byte bits) {
		return new HideSettings(
				(bits & BIT_HELMET) != 0,
				(bits & BIT_CHESTPLATE) != 0,
				(bits & BIT_LEGGINGS) != 0,
				(bits & BIT_BOOTS) != 0,
				(bits & BIT_ELYTRA) != 0);
	}

	/**
	 * Whether the armor piece in this slot is drawn. The elytra is asked for
	 * separately through {@link #elytra()}, because it shares the chest slot
	 * with chestplates but is its own choice.
	 */
	public boolean showsArmor(EquipmentSlot slot) {
		return switch (slot) {
			case HEAD -> this.helmet;
			case CHEST -> this.chestplate;
			case LEGS -> this.leggings;
			case FEET -> this.boots;
			default -> true;
		};
	}

	public HideSettings with(EquipmentSlot slot, boolean shown) {
		return switch (slot) {
			case HEAD -> new HideSettings(shown, this.chestplate, this.leggings, this.boots, this.elytra);
			case CHEST -> new HideSettings(this.helmet, shown, this.leggings, this.boots, this.elytra);
			case LEGS -> new HideSettings(this.helmet, this.chestplate, shown, this.boots, this.elytra);
			case FEET -> new HideSettings(this.helmet, this.chestplate, this.leggings, shown, this.elytra);
			default -> this;
		};
	}

	public HideSettings withElytra(boolean shown) {
		return new HideSettings(this.helmet, this.chestplate, this.leggings, this.boots, shown);
	}
}
