package com.trickfire.foliage;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.math.BlockVector3;

import org.junit.jupiter.api.Test;

/**
 * Paints a patch of imaginary flat ground and measures what comes out.
 *
 * <p>Flat ground is the worst case: every column can take a tree, so nothing
 * thins the result except the noise and the spacing rule. Whatever this
 * reports is the densest the preset can be.
 */
class ForestDensityTest {

	private static final int SIZE = 160;
	private static final int ORIGIN = 2000;

	/** What one simulated run produced. */
	private record Outcome(List<BlockVector2> trees, double percentOfColumns, double minGap,
			double meanNearest, double clearingFraction) {
	}

	/** Bushes are not trees, and a clearing full of shrubs is still a clearing. */
	private static boolean isCanopy(Preset.Layer layer) {
		return layer.tree() && layer.feature().contains("/trees/");
	}

	/**
	 * A smooth lattice field standing in for BIOME_INFO_NOISE. It is not the
	 * same noise, but it has the same shape: values in roughly [-1, 1] that
	 * drift slowly, so the parts of the density logic that depend on the field
	 * rising and falling get exercised.
	 */
	private static final NoiseField FIELD = ForestDensityTest::valueNoise;

	private static double valueNoise(double x, double z) {
		int x0 = (int) Math.floor(x);
		int z0 = (int) Math.floor(z);
		double fx = smooth(x - x0);
		double fz = smooth(z - z0);
		double top = lattice(x0, z0) * (1 - fx) + lattice(x0 + 1, z0) * fx;
		double bottom = lattice(x0, z0 + 1) * (1 - fx) + lattice(x0 + 1, z0 + 1) * fx;
		return top * (1 - fz) + bottom * fz;
	}

	private static double smooth(double t) {
		return t * t * (3 - 2 * t);
	}

	private static double lattice(int x, int z) {
		long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL;
		h ^= h >>> 29;
		h *= 0xBF58476D1CE4E5B9L;
		h ^= h >>> 32;
		return (h >>> 11) / (double) (1L << 52) * 2.0 - 1.0;
	}

	private static Outcome paint(List<Preset.Layer> layers, double scale, int spacingRadius) {
		return paint(layers, scale, spacingRadius, FoliageCommand.DEFAULT_PATCH);
	}

	private static Outcome paint(List<Preset.Layer> layers, double scale, int spacingRadius, double patch) {
		long seed = 42;
		Spacing spacing = new Spacing(spacingRadius);
		List<BlockVector2> trees = new ArrayList<>();

		List<BlockVector2> canopy = new ArrayList<>();

		for (Preset.Layer layer : layers) {
			if (!layer.tree()) {
				continue;
			}
			boolean tall = isCanopy(layer);
			ColumnChance chance = new ColumnChance(layer, scale, FIELD, patch, new Random(seed++));

			// the same row-major sweep the layer visitor makes
			for (int x = 0; x < SIZE; x++) {
				for (int z = 0; z < SIZE; z++) {
					BlockVector2 column = BlockVector2.at(ORIGIN + x, ORIGIN + z);
					if (!chance.test(column)) {
						continue;
					}
					BlockVector3 ground = BlockVector3.at(column.x(), 64, column.z());
					if (!spacing.isFree(ground)) {
						continue;
					}
					spacing.occupy(ground);
					trees.add(column);
					if (tall) {
						canopy.add(column);
					}
				}
			}
		}

		return new Outcome(trees, 100.0 * trees.size() / (SIZE * (double) SIZE),
				minGap(trees), meanNearest(trees), clearingFraction(canopy));
	}

	private static double minGap(List<BlockVector2> trees) {
		double min = Double.MAX_VALUE;
		for (int i = 0; i < trees.size(); i++) {
			for (int j = i + 1; j < trees.size(); j++) {
				min = Math.min(min, distance(trees.get(i), trees.get(j)));
			}
		}
		return trees.size() < 2 ? Double.NaN : min;
	}

	private static double meanNearest(List<BlockVector2> trees) {
		if (trees.size() < 2) {
			return Double.NaN;
		}
		double total = 0.0;
		for (int i = 0; i < trees.size(); i++) {
			double nearest = Double.MAX_VALUE;
			for (int j = 0; j < trees.size(); j++) {
				if (i != j) {
					nearest = Math.min(nearest, distance(trees.get(i), trees.get(j)));
				}
			}
			total += nearest;
		}
		return total / trees.size();
	}

	/** Share of 16 by 16 cells with no tree at all, which is the patchiness. */
	private static double clearingFraction(List<BlockVector2> trees) {
		int cells = SIZE / 16;
		boolean[][] used = new boolean[cells][cells];
		for (BlockVector2 tree : trees) {
			int cx = Math.min(cells - 1, (tree.x() - ORIGIN) / 16);
			int cz = Math.min(cells - 1, (tree.z() - ORIGIN) / 16);
			used[cx][cz] = true;
		}
		int empty = 0;
		for (boolean[] row : used) {
			for (boolean cell : row) {
				if (!cell) {
					empty++;
				}
			}
		}
		return empty / (double) (cells * cells);
	}

	private static double distance(BlockVector2 a, BlockVector2 b) {
		double dx = a.x() - (double) b.x();
		double dz = a.z() - (double) b.z();
		return Math.sqrt(dx * dx + dz * dz);
	}

	private static void report(String label, Outcome outcome) {
		System.out.printf(
				"%-24s planted=%-5d  %5.2f%% of columns  closest=%.2f  mean gap=%.2f  treeless ground=%.0f%%%n",
				label, outcome.trees().size(), outcome.percentOfColumns(), outcome.minGap(),
				outcome.meanNearest(), 100.0 * outcome.clearingFraction());
	}

	@Test
	void spacingDecidesHowCloseTrunksGet() {
		Preset preset = Presets.get("temperate_forest");
		assertNotNull(preset, "temperate_forest preset should be in the jar");

		System.out.println("-- what each spacing gives, on flat ground where every column can take a tree");
		for (int radius : new int[] { 0, 3, 4, 5, 6, 7, 8 }) {
			report("spacing " + radius, paint(preset.layers(), 1.0, radius));
		}
		System.out.println("-- scale thins it further at the default spacing");
		for (double scale : new double[] { 0.5, 0.75 }) {
			report("scale " + scale, paint(preset.layers(), scale, FoliageCommand.DEFAULT_SPACING));
		}

		System.out.println("-- squeezing the noise pattern, at the default spacing");
		for (double patch : new double[] { 1.0, 2.0, 3.0, 5.0 }) {
			report("patch " + patch, paint(preset.layers(), 1.0, FoliageCommand.DEFAULT_SPACING, patch));
		}

		Outcome spaced = paint(preset.layers(), 1.0, FoliageCommand.DEFAULT_SPACING);
		Outcome unspaced = paint(preset.layers(), 1.0, 0);

		assertTrue(spaced.minGap() > FoliageCommand.DEFAULT_SPACING,
				"no two trunks should sit inside each other's claimed disc, got " + spaced.minGap());
		assertTrue(spaced.percentOfColumns() < unspaced.percentOfColumns(),
				"spacing should thin the result");
	}

	@Test
	void theDefaultLeavesRoomToWalk() {
		Preset preset = Presets.get("temperate_forest");
		assertNotNull(preset);

		Outcome outcome = paint(preset.layers(), 1.0, FoliageCommand.DEFAULT_SPACING);
		report("default", outcome);

		// a beech or fancy oak canopy is five to seven blocks across, so trunks
		// any closer than that read as a wall rather than a wood
		assertTrue(outcome.meanNearest() >= 5.0,
				"trunks should average at least five blocks apart, got " + outcome.meanNearest());
		assertTrue(outcome.percentOfColumns() < 3.5,
				"more than one tree per thirty columns is a thicket, got " + outcome.percentOfColumns());

		// the treeless figure above is reported, not asserted: the stand-in
		// field interpolates four lattice corners, which pulls values toward the
		// middle and understates how often real Perlin sits near its floor. How
		// much open ground the threshold actually carves can only be seen in
		// game, against BIOME_INFO_NOISE itself
	}

	@Test
	void theNoiseLeavesGaps() {
		Preset preset = Presets.get("temperate_forest");
		assertNotNull(preset);

		// sweep a long strip so the noise has room to rise and fall
		List<Double> perChunk = new ArrayList<>();
		Preset.Layer trees = preset.layers().stream().filter(Preset.Layer::tree).findFirst().orElseThrow();
		assertNotNull(trees.noise(), "the tree layer should carry a noise field");

		for (int chunk = 0; chunk < 64; chunk++) {
			ColumnChance chance = new ColumnChance(trees, 1.0, FIELD, 1.0, new Random(chunk));
			int hits = 0;
			for (int i = 0; i < 256; i++) {
				if (chance.test(BlockVector2.at(chunk * 16 + (i % 16), i / 16))) {
					hits++;
				}
			}
			perChunk.add(hits / 256.0);
		}

		double max = perChunk.stream().mapToDouble(Double::doubleValue).max().orElse(0);
		double min = perChunk.stream().mapToDouble(Double::doubleValue).min().orElse(0);
		long bare = perChunk.stream().filter(value -> value == 0.0).count();
		System.out.printf("noise sweep: densest chunk %.1f%%, thinnest %.1f%%, bare chunks %d of 64%n",
				100 * max, 100 * min, bare);

		assertTrue(max > min, "the noise should make density vary across the world");
		assertTrue(bare > 0, "low noise should produce chunks with no attempts at all");
	}
}
