package com.trickfire.foliage;

import java.util.List;

import javax.annotation.Nullable;

/**
 * One biome's worth of surface decoration, flattened into layers that get
 * painted one after another.
 *
 * @param id     the slug the command takes
 * @param name   display name
 * @param biome  the biome the layers were read from, for {@code //setbiome}
 * @param layers in the order the biome itself generates them, so trees land
 *               before the ground cover that keys off logs and leaves
 */
record Preset(String id, String name, String biome, List<Preset.Layer> layers) {

	/** The noise field Minecraft samples to decide how much to place where. */
	record Noise(double ratio, double factor, double offset) {
	}

	/**
	 * @param feature a configured feature id, as WorldEdit's {@code //feature} takes
	 * @param share   expected attempts per chunk, before noise. Divided by the
	 *                256 columns in a chunk it gives a per-column chance
	 * @param noise   the field that shapes where this clumps, null for layers
	 *                the biome spreads evenly
	 * @param tree    whether this plants trunks, and so wants minimum spacing
	 */
	record Layer(String feature, double share, @Nullable Noise noise, boolean tree) {
	}
}
