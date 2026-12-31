# tfc-asphalt

Asphalt in the sixteen dye colours, block, slab and stairs each, cut from plain
asphalt on a stonecutter. No dye, no new recipe to learn, and the same surface
underfoot as the black one.

## The blocks

Forty-eight in total, `<colour>_asphalt_block`, `<colour>_asphalt_slab` and
`<colour>_asphalt_stairs` for every vanilla dye colour. They sit in the Create:
Diesel Generators creative tab next to the asphalt they come from, added with
`BuildCreativeModeTabContentsEvent` rather than a tab of their own.

Each one carries the properties Diesel Generators gives its asphalt: andesite
hardness, pickaxe only, and the 1.25 speed factor, so a coloured runway is as
fast to walk as a black one. The map colour is the one that belongs to the dye
rather than black, so an airport is readable on a map. The properties are
written out here rather than copied off the real asphalt block, which keeps
this mod off Diesel Generators' classpath and out of its load order; they are
eight words in `CDGBlocks` and are repeated in `AsphaltBlocks.properties`.

All forty-eight go into `#tfc_spawnguard:no_mob_spawn`, so coloured asphalt is
as unlit and empty as plain asphalt. That tag file is written into Spawn
Guard's namespace from here, which is the additive way round: that mod does not
need to know this one exists.

## The stonecutter

One stonecutter recipe per output, with `#tfc_asphalt:asphalt_blocks` as the
ingredient. The tag holds plain asphalt plus all sixteen colours, so any
asphalt block cuts into any colour, in any of the three shapes, at the usual
rates: one for a block, two for a slab, one for a stair.

Going back the other way is one more recipe, `#tfc_asphalt:coloured_asphalt_blocks`
into plain asphalt. That tag leaves plain asphalt out on purpose, otherwise
plain asphalt in the stonecutter would offer plain asphalt as a result. Cutting
a colour into the same colour is still in the list, which is the price of one
tag covering sixteen outputs.

That recipe is the one file written by hand rather than generated, in
`src/main/resources`, because the result is another mod's item and datagen has
no handle on it in a dev workspace. It carries a `neoforge:mod_loaded`
condition so it drops out quietly if Diesel Generators ever leaves the pack.

Slabs never cut back into blocks, so there is no way to multiply material.

## Textures

Sixteen tints of the Diesel Generators asphalt texture, made with the repo's
own [`dye`](../../tools/dye) tool and committed as art:

```sh
./tint-textures.sh <path to createdieselgenerators jar>
```

Each target is a vanilla dye colour at 80% of its Oklab lightness, with chroma
pulled in only as far as sRGB requires. Full-brightness dye colours come out as
concrete with grain on it, and anything under about 70% turns the dark half of
the palette into sixteen shades of soot. The anchor is the texture's own
dominant grey, so every pixel keeps its distance from it and the grain survives
the move.

Tinting at runtime with a `BlockColor` was the other option and is why vanilla
leaves and grass need only one texture. It was not worth it here: a multiply
against a texture this dark lands everything near black, so it would have meant
shipping a lightened asphalt anyway, and tint indices are a known rough edge on
Create contraptions.

## Build

```sh
./gradlew runData        # regenerate models, loot, recipes, tags and names
./gradlew build          # from this directory
../../build-mod.sh       # or from the repo root, also copies the jar into overrides
```

`src/generated/resources` is committed. Run `runData` after touching anything
in `AsphaltBlocks` or `AsphaltData` and commit what it writes.

`build-mod.sh` drops `tfc-asphalt.jar` into `overrides/shared/mods/`. It has to
be on both sides: these are real blocks, so a client without them cannot join a
server with them. Ship it as a minor version bump.

## Maintenance

Diesel Generators is an optional dependency, declared `AFTER` so the creative
tab exists by the time the tab event runs. Without it the blocks still work;
you just lose the way into them, since every recipe starts from asphalt.

Two things fail quietly rather than loudly if that mod renames something. The
tag entry for `createdieselgenerators:asphalt_block` is optional, so a rename
takes plain asphalt out of the stonecutter list with nothing in the log, and
`tint-textures.sh` reads `textures/block/asphalt.png` out of the jar by path.
Check both after a Diesel Generators update. The speed factor is worth a glance
too: it is a number in their source, not something this mod can read.
