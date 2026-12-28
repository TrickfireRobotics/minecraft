package com.trickfire.foliage;

import java.util.ArrayList;
import java.util.List;

import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.IncompleteRegionException;
import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.MaxChangedBlocksException;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.function.GroundFunction;
import com.sk89q.worldedit.function.mask.BlockCategoryMask;
import com.sk89q.worldedit.function.mask.Mask;
import com.sk89q.worldedit.function.mask.Masks;
import com.sk89q.worldedit.function.operation.Operations;
import com.sk89q.worldedit.function.visitor.LayerVisitor;
import com.sk89q.worldedit.regions.FlatRegion;
import com.sk89q.worldedit.regions.Region;
import com.sk89q.worldedit.regions.Regions;
import com.sk89q.worldedit.util.SideEffect;
import com.sk89q.worldedit.util.SideEffectSet;
import com.sk89q.worldedit.world.World;
import com.sk89q.worldedit.world.block.BlockCategories;
import com.sk89q.worldedit.world.generation.ConfiguredFeatureType;

import net.minecraft.server.level.ServerPlayer;

/**
 * Paints features across a player's WorldEdit selection.
 *
 * <p>Every column in the selection is walked from its top down to the first
 * block that is not air, which is what makes this follow hand-built terrain
 * rather than the world's generated height. Each layer gets its own density
 * roll, and the whole run shares one edit session so a single {@code //undo}
 * takes all of it back.
 */
final class FoliagePainter {

	/**
	 * @param placed  features that reported a change
	 * @param layers  layers that actually ran
	 * @param missing feature ids that are not in the registry, usually a mod
	 *                that is not installed
	 */
	record Result(int placed, int layers, List<String> missing) {
	}

	private FoliagePainter() {
	}

	static Result paint(ServerPlayer player, List<Preset.Layer> layers, double scale, int spacingRadius,
			double patch) throws FoliageException {
		LocalSession session = WorldEdit.getInstance().getSessionManager()
				.findByName(player.getGameProfile().getName());

		if (session == null) {
			throw new FoliageException("WorldEdit does not know you yet. Run //wand and make a selection first.");
		}

		World world = session.getSelectionWorld();
		if (world == null) {
			throw new FoliageException("No selection. Mark two corners with //wand, //pos1 and //pos2.");
		}

		Region region;
		try {
			region = session.getSelection(world);
		} catch (IncompleteRegionException e) {
			throw new FoliageException("Your selection is only half made. Set both corners first.");
		}

		FlatRegion flat;
		try {
			flat = Regions.asFlatRegion(region);
		} catch (IllegalArgumentException e) {
			throw new FoliageException(
					"That selection shape cannot be walked column by column. Use a cuboid, cylinder or polygon.");
		}

		List<Preset.Layer> ready = new ArrayList<>();
		List<ConfiguredFeatureType> types = new ArrayList<>();
		List<String> missing = new ArrayList<>();

		for (Preset.Layer layer : layers) {
			ConfiguredFeatureType type = ConfiguredFeatureType.REGISTRY.get(layer.feature());

			if (type == null) {
				missing.add(layer.feature());
			} else if (layer.share() > 0.0) {
				ready.add(layer);
				types.add(type);
			}
		}

		if (ready.isEmpty()) {
			throw new FoliageException(missing.isEmpty()
					? "Nothing to place at that density."
					: "None of those features are loaded: " + String.join(", ", missing));
		}

		int minY = Regions.minimumBlockY(region);
		int maxY = Regions.maximumBlockY(region);
		int placed = 0;

		// one set for the whole run, so oak does not land on top of beech
		Spacing spacing = new Spacing(spacingRadius);

		EditSession edit = WorldEdit.getInstance().newEditSessionBuilder().world(world).maxBlocks(-1).build();

		// worldgen writes leaves with UPDATE_KNOWN_SHAPE, which tells the game not
		// to re-derive their decay distance. WorldEdit drops the flag and runs the
		// shape updates anyway, and each one queues a block tick on the leaf; the
		// tick recomputes the distance honestly, cannot find a log within reach
		// through the gaps in a canopy, and the tree strips itself bare over the
		// next few minutes. Turning both shape passes off is what that flag meant
		edit.setSideEffectApplier(SideEffectSet.defaults()
				.with(SideEffect.VALIDATION, SideEffect.State.OFF)
				.with(SideEffect.NEIGHBORS, SideEffect.State.OFF));

		// nothing this run places may land on wood. Vanilla already refuses to
		// put leaves over a log, but a couple of its writes skip that check,
		// among them the rooted dirt a bending trunk drops under itself, so the
		// session gets the last word
		edit.setMask(Masks.negate(new BlockCategoryMask(edit, BlockCategories.LOGS)));
		Mask groundMask = new GroundMask(edit);

		try {
			for (int i = 0; i < ready.size(); i++) {
				Preset.Layer layer = ready.get(i);
				GroundFunction ground = new GroundFunction(groundMask,
						new SurfaceFeature(edit, types.get(i), layer.tree() ? spacing : null));
				LayerVisitor visitor = new LayerVisitor(flat, minY, maxY, ground);
				visitor.setMask(new ColumnChance(layer, scale, BiomeNoise.INSTANCE, patch));

				Operations.completeLegacy(visitor);
				placed += ground.getAffected();
			}
		} catch (MaxChangedBlocksException e) {
			throw new FoliageException("Hit WorldEdit's block limit partway through. //undo takes back what landed.");
		} finally {
			edit.close();
			session.remember(edit);
		}

		return new Result(placed, ready.size(), missing);
	}
}
