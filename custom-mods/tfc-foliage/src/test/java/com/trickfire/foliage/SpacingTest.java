package com.trickfire.foliage;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sk89q.worldedit.math.BlockVector3;

import org.junit.jupiter.api.Test;

class SpacingTest {

	private static BlockVector3 at(int x, int z) {
		return BlockVector3.at(x, 64, z);
	}

	@Test
	void claimsADiscAroundWhatItTakes() {
		Spacing spacing = new Spacing(3);
		spacing.occupy(at(0, 0));

		assertFalse(spacing.isFree(at(0, 0)));
		assertFalse(spacing.isFree(at(3, 0)), "straight out to the radius is claimed");
		assertFalse(spacing.isFree(at(2, 2)), "inside the disc is claimed");
		assertTrue(spacing.isFree(at(4, 0)), "one past the radius is free");
		assertTrue(spacing.isFree(at(3, 3)), "the corner is outside the disc");
	}

	@Test
	void ignoresHeight() {
		Spacing spacing = new Spacing(3);
		spacing.occupy(BlockVector3.at(10, 64, 10));

		assertFalse(spacing.isFree(BlockVector3.at(10, 200, 10)),
				"a column is claimed whatever height the ground sits at");
	}

	@Test
	void zeroRadiusNeverBlocks() {
		Spacing spacing = new Spacing(0);
		spacing.occupy(at(0, 0));

		assertTrue(spacing.isFree(at(0, 0)));
	}
}
