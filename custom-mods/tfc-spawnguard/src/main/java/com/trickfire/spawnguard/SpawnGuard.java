package com.trickfire.spawnguard;

import java.util.EnumSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/**
 * Blocks the game's own mob spawning on the blocks in
 * {@code #tfc_spawnguard:no_mob_spawn}, so a floor made of them needs no
 * lighting to stay empty.
 *
 * <p>Minecraft decides whether a block can be spawned on in code, through
 * {@code BlockBehaviour.Properties.isValidSpawn}, so there is no tag or
 * datapack to point at a block and nothing to configure per block. This is the
 * closest hook to that: the spawn is already picked, the mob is already built,
 * and the block it would stand on decides whether it gets to join the world.
 */
@EventBusSubscriber(modid = SpawnGuardMod.ID)
public final class SpawnGuard {

	/** Blocks nothing spawns on by itself. Additive, so a datapack can extend it. */
	public static final TagKey<Block> NO_MOB_SPAWN = TagKey.create(Registries.BLOCK,
			ResourceLocation.fromNamespaceAndPath(SpawnGuardMod.ID, "no_mob_spawn"));

	/**
	 * Spawns the world does on its own. Everything else a mob can arrive by
	 * is somebody's decision, so spawners, spawn eggs, breeding, raids,
	 * structures and jockeys all still work on a guarded block.
	 */
	private static final Set<MobSpawnType> WORLD_SPAWNS = EnumSet.of(
			MobSpawnType.NATURAL,
			MobSpawnType.CHUNK_GENERATION,
			MobSpawnType.PATROL,
			MobSpawnType.REINFORCEMENT);

	private SpawnGuard() {
	}

	@SubscribeEvent
	public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
		if (!WORLD_SPAWNS.contains(event.getSpawnType())) {
			return;
		}

		BlockPos feet = BlockPos.containing(event.getX(), event.getY(), event.getZ());
		if (!isGuarded(event.getLevel(), feet)) {
			return;
		}

		event.setSpawnCancelled(true);
		event.setCanceled(true);
	}

	/**
	 * Both the block the mob stands on and the one it stands in, because a
	 * slab or a stair is not a full block: the game counts it as free space
	 * and spawns the mob inside it rather than above it.
	 */
	private static boolean isGuarded(BlockGetter level, BlockPos feet) {
		return level.getBlockState(feet).is(NO_MOB_SPAWN)
				|| level.getBlockState(feet.below()).is(NO_MOB_SPAWN);
	}
}
