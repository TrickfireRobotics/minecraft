package com.trickfire.foliage;

import java.util.Random;

import javax.annotation.Nullable;

import com.sk89q.worldedit.function.mask.Mask2D;
import com.sk89q.worldedit.math.BlockVector2;

/**
 * Decides whether a column gets an attempt, reading the same noise field
 * Minecraft does.
 *
 * <p>This is the difference between a forest and a carpet. A biome's tree
 * count is not a flat number, it comes from noise sampled per position, and
 * over large stretches that noise sits low enough to yield nothing at all.
 * Those stretches are the clearings between groves. Averaging the noise away
 * gives an even spread of trees at the mean density, which is uniformly too
 * thick and has no gaps anywhere.
 *
 * <p>The count formula matches {@code NoiseBasedCountPlacement}: the noise is
 * read at the position divided by the factor, shifted by the offset, scaled by
 * the ratio and rounded up. Dividing by a chunk's 256 columns turns a per-chunk
 * count into a per-column chance.
 *
 * <p>One deliberate departure: the factor can be divided down. At the biome's
 * own factor of 90 a grove or a clearing runs well over a hundred blocks, so a
 * hand-sized selection usually sits inside a single lobe and comes out evenly
 * thick. Squeezing the pattern keeps the shape and brings it to a size that
 * fits what someone is actually building on.
 */
final class ColumnChance implements Mask2D {

	private static final double CHUNK_COLUMNS = 256.0;

	/**
	 * Fraction of a layer's peak count below which ground is left open.
	 *
	 * <p>Minecraft rounds the noise count up, so a field that has sunk almost
	 * to its floor still asks for one attempt rather than none, and over a
	 * whole selection those stragglers fill in every clearing. Treating the
	 * bottom of the range as empty is what turns an evenly speckled wood into
	 * groves with open ground between them.
	 */
	private static final double CLEARING_THRESHOLD = 0.15;

	private final double share;
	@Nullable
	private final Preset.Noise noise;
	private final double scale;
	private final NoiseField field;
	private final Random random;

	private final double patch;

	ColumnChance(Preset.Layer layer, double scale, NoiseField field, double patch) {
		this(layer, scale, field, patch, new Random());
	}

	ColumnChance(Preset.Layer layer, double scale, NoiseField field, double patch, Random random) {
		this.share = layer.share();
		this.noise = layer.noise();
		this.scale = scale;
		this.field = field;
		this.patch = patch <= 0 ? 1.0 : patch;
		this.random = random;
	}

	@Override
	public boolean test(BlockVector2 column) {
		double count = 1.0;

		if (noise != null) {
			// dividing the factor squeezes the whole pattern, so the groves and
			// clearings land at a size you can see inside one selection
			double span = noise.factor() / patch;
			double value = field.at(column.x() / span, column.z() / span);
			count = Math.ceil((value + noise.offset()) * noise.ratio());

			if (count <= noise.ratio() * CLEARING_THRESHOLD) {
				return false;
			}
		}

		return random.nextDouble() < share * count / CHUNK_COLUMNS * scale;
	}
}
