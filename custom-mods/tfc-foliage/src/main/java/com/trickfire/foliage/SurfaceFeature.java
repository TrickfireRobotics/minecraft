package com.trickfire.foliage;

import java.util.ArrayList;
import java.util.List;

import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.WorldEditException;
import com.sk89q.worldedit.function.RegionFunction;
import com.sk89q.worldedit.function.generator.FeatureGenerator;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.world.block.BlockState;
import com.sk89q.worldedit.world.block.BlockTypes;
import com.sk89q.worldedit.world.generation.ConfiguredFeatureType;

import javax.annotation.Nullable;

/**
 * Runs one configured feature on top of the ground block of a column.
 *
 * <p>Whatever ground cover is standing there gets cleared first, so the plant
 * starts where the grass was rather than on top of it. Each feature keeps its
 * own checks for what it can stand on, so a column that cannot take this
 * particular plant simply reports no change and the cover goes back.
 */
final class SurfaceFeature implements RegionFunction {

	/** Blocks of cover to clear, which is the height of a large fern. */
	private static final int COVER = 2;

	private final EditSession edit;
	private final FeatureGenerator feature;
	@Nullable
	private final Spacing spacing;

	SurfaceFeature(EditSession edit, ConfiguredFeatureType type, @Nullable Spacing spacing) {
		this.edit = edit;
		this.feature = new FeatureGenerator(edit, type);
		this.spacing = spacing;
	}

	@Override
	public boolean apply(BlockVector3 ground) throws WorldEditException {
		if (spacing != null && !spacing.isFree(ground)) {
			return false;
		}

		BlockVector3 position = ground.add(0, 1, 0);
		List<BlockState> cover = new ArrayList<>(COVER);

		for (int i = 0; i < COVER; i++) {
			BlockState existing = edit.getBlock(position.add(0, i, 0));

			if (existing.getBlockType().getMaterial().isAir()) {
				break;
			}
			if (!GroundMask.isCover(existing)) {
				return false;
			}

			cover.add(existing);
		}

		// clear from the history and the live world both: a feature reads the
		// world to decide where it may put a log, and will not start inside
		// grass. The second write carries the session's own side effects, or it
		// would undo the shape-update suppression the leaves depend on
		for (int i = 0; i < cover.size(); i++) {
			BlockVector3 at = position.add(0, i, 0);
			edit.setBlock(at, BlockTypes.AIR.getDefaultState());
			edit.getWorld().setBlock(at, BlockTypes.AIR.getDefaultState(), edit.getSideEffectApplier());
		}

		if (feature.apply(position)) {
			if (spacing != null) {
				spacing.occupy(ground);
			}
			return true;
		}

		for (int i = 0; i < cover.size(); i++) {
			edit.setBlock(position.add(0, i, 0), cover.get(i));
		}

		return false;
	}
}
