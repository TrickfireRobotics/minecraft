# tfc-spawnguard

A NeoForge mod that stops the world spawning mobs on the blocks in one tag.
Asphalt is in it, so a runway, an apron or a plaza is empty at night without a
single light on it.

## The problem

Hostile spawning asks two questions about a spot: is it dark enough, and is the
block underneath one mobs can stand on. The first is the only one a builder can
answer, so keeping a large flat area clear means lighting all of it. On an
airport that is the one thing you cannot do: lights sit in the surface, planes
sit on the surface, and anything tall enough to see is something to taxi around.

The second question is decided in code. Every block carries an `isValidSpawn`
predicate set when it is registered, which is why mobs never spawn on leaves,
glass, barriers or magma without anyone configuring it. There is no block tag
behind it and no datapack that can reach it, so a modded block either got it
right when it was written or it did not.

## What this does

`#tfc_spawnguard:no_mob_spawn` is that missing tag. Anything in it is a surface
the world refuses to spawn on, dark or not. It ships holding the three Create:
Diesel Generators asphalt blocks:

```json
{
	"values": [
		{ "id": "createdieselgenerators:asphalt_block", "required": false },
		{ "id": "createdieselgenerators:asphalt_slab", "required": false },
		{ "id": "createdieselgenerators:asphalt_stairs", "required": false }
	]
}
```

The entries are optional, so pulling Diesel Generators out of the pack leaves an
empty tag rather than a failed datapack load. Adding a block is a datapack and
not a rebuild, same as the pickguard tags.

Both the block the mob would stand on and the one it would stand in are checked,
because a slab or a stair is not a full block: the game treats the rest of that
block as free space and spawns the mob inside it rather than on top of it.

## What still spawns

Only the spawns the world does by itself are blocked: the natural cycle, chunk
generation, pillager patrols and zombie reinforcements. Everything else is
somebody's decision and is left alone, so a spawner, a trial spawner, a spawn
egg, breeding, a raid, a structure's own mobs and a chicken jockey all work on
asphalt exactly as they do anywhere else.

Nothing stops a mob walking onto a guarded block, or being pushed, dragged or
teleported onto one. This is about where mobs appear, not where they are allowed
to be.

## How it works

`FinalizeSpawnEvent` with `setSpawnCancelled`, which NeoForge injects into every
`Mob.finalizeSpawn` call site. That is late in the spawn flow, after the mob
object exists, which costs an object the game then throws away; the earlier
`MobSpawnEvent.SpawnPlacementCheck` would avoid that but only fires for spawns
that go through `SpawnPlacements.checkSpawnRules`, which patrols and a few
modded spawners skip. One hook that catches everything beats two that split the
cases.

## Build

```sh
./gradlew build          # from this directory
../../build-mod.sh       # or from the repo root, also copies the jar into overrides
```

`build-mod.sh` drops `tfc-spawnguard.jar` into `overrides/shared/mods/`, so
commit the source and the jar together.

## Both sides

The jar ships in `shared/mods` even though spawning is server work and the mod
has no client code at all. That is for singleplayer: the integrated server runs
the same spawn flow, and a world built with the pack should behave the same way
whether or not anyone else is in it.

## Maintenance

`FinalizeSpawnEvent`, `setSpawnCancelled` and `MobSpawnType` are NeoForge and
vanilla API, so a Minecraft update that renames or reshapes them is a compile
error rather than a quiet no-op. The one thing that can fail silently is the
tag: if Diesel Generators ever renames its asphalt blocks, the optional entries
drop out and mobs come back, with nothing in the log to say so. Check the ids
after a Diesel Generators update.
