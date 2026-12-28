package com.trickfire.foliage;

import com.sk89q.worldedit.extent.Extent;
import com.sk89q.worldedit.function.mask.AbstractExtentMask;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.world.block.BlockCategories;
import com.sk89q.worldedit.world.block.BlockState;
import com.sk89q.worldedit.world.registry.BlockMaterial;

/**
 * What a plant can be stood on.
 *
 * <p>The column walk stops at the first block this accepts, so everything it
 * turns down is something the walk falls through on its way to the real
 * surface. That is deliberate for two kinds of block:
 *
 * <ul>
 * <li>Wood and leaves, because a canopy is the top of every column it covers,
 * and treating it as ground plants the next layer in the branches of the last
 * one.
 * <li>Ground cover, because grass and ferns are what a trunk is meant to
 * replace, not what it is meant to stand on.
 * </ul>
 *
 * <p>Water is neither ground nor cover, so a pond is walked through to its bed
 * and then refused there, which keeps trees out of the water.
 */
final class GroundMask extends AbstractExtentMask {

	GroundMask(Extent extent) {
		super(extent);
	}

	/**
	 * Whether this is something a plant grows through rather than on: grass,
	 * ferns, flowers, snow, anything you can walk into. Never a liquid.
	 */
	static boolean isCover(BlockState block) {
		BlockMaterial material = block.getBlockType().getMaterial();

		if (material.isAir() || material.isLiquid()) {
			return false;
		}

		return material.isReplacedDuringPlacement() || !material.isMovementBlocker();
	}

	@Override
	public boolean test(BlockVector3 position) {
		BlockState block = getExtent().getBlock(position);

		if (!block.getBlockType().getMaterial().isMovementBlocker() || isCover(block)) {
			return false;
		}

		return !BlockCategories.LOGS.contains(block) && !BlockCategories.LEAVES.contains(block);
	}
}
