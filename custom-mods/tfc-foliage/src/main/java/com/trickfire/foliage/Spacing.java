package com.trickfire.foliage;

import java.util.HashSet;
import java.util.Set;

import com.sk89q.worldedit.math.BlockVector3;

/**
 * Keeps trunks off each other's toes.
 *
 * <p>Worldgen gets away with attempting far more trees than it plants, because
 * each one that lands blocks its neighbours by filling the space they needed.
 * Painting column by column lands a much higher share of its attempts, so
 * without a spacing rule the result is trunks a block or two apart. One set is
 * shared by every tree layer in a run, so species do not stack either.
 */
final class Spacing {

	private final int radius;
	private final Set<Long> taken = new HashSet<>();

	Spacing(int radius) {
		this.radius = radius;
	}

	boolean isFree(BlockVector3 position) {
		return radius <= 0 || !taken.contains(key(position.x(), position.z()));
	}

	void occupy(BlockVector3 position) {
		if (radius <= 0) {
			return;
		}

		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				if (dx * dx + dz * dz <= radius * radius) {
					taken.add(key(position.x() + dx, position.z() + dz));
				}
			}
		}
	}

	private static long key(int x, int z) {
		return ((long) x << 32) ^ (z & 0xffffffffL);
	}
}
