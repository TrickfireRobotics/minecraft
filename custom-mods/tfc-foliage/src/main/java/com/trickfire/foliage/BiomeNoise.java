package com.trickfire.foliage;

import net.minecraft.world.level.biome.Biome;

/**
 * The field Minecraft's own {@code NoiseBasedCountPlacement} reads, which is
 * what makes the painted result line up with the mod's generated forests
 * rather than merely resembling them.
 */
final class BiomeNoise implements NoiseField {

	static final NoiseField INSTANCE = new BiomeNoise();

	private BiomeNoise() {
	}

	@Override
	@SuppressWarnings("removal")
	public double at(double x, double z) {
		return Biome.BIOME_INFO_NOISE.getValue(x, z, false);
	}
}
