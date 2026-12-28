# Foliage

Adds `/foliage`, which plants Still Life's own trees, bushes and ground cover
across a WorldEdit selection, following the surface of terrain you built by
hand.

WorldEdit can already place a single worldgen feature (`//feature`) or paint one
with a brush (`//br feature`), but there is no way to run a whole biome's worth
of decoration over a selection, and the brush rolls its density over a 3D region
rather than per surface column. This fills that gap.

## Commands

All of it needs permission level 2 and a WorldEdit selection.

```
/foliage preset <preset> [scale] [spacing] [patch]
/foliage feature <configured-feature> <density>
/foliage list [text]
```

- `preset` runs every layer of one biome's surface decoration in the order the
  biome itself generates them, so trees land before the podzol and grass that
  key off logs and leaves. `scale` multiplies all densities at once, so `0.5` is
  a thinner wood and `2` a thicker one, though it has little effect while
  spacing is the binding constraint. `spacing` is how many blocks of clear
  ground a trunk claims around itself, 6 by default. `patch` squeezes the noise
  pattern so groves and clearings come at a size that fits a build, 3 by
  default, where 1 is the biome's own scale.
- `feature` runs one configured feature at a density you pick, in percent of
  surface columns.
- `list` shows preset names, narrowed by a substring.

Everything in one run shares a single edit session, so one `//undo` takes all of
it back.

### Matching the biome

The presets only cover plants. Grass colour, fog and mob spawns come from the
biome itself, so for terrain that reads as the real thing:

```
//setbiome still_life:temperate_forest
/foliage preset temperate_forest
```

Each preset records the biome it came from, which is what `//setbiome` wants.

## How the densities were worked out

`gen-presets.py` reads a worldgen mod's jar and, for every biome, takes the
vegetal decoration step. For each placed feature in that step it walks the
placement modifiers and works out how many attempts the feature makes per
chunk: `count` multiplies and `rarity_filter` divides. Divided by the 256
columns in a chunk that gives a per-column chance, which is what the painter
needs.

### The noise is kept, not averaged

A biome's tree count is not a flat number. It comes from `noise_based_count`,
which samples Minecraft's `BIOME_INFO_NOISE` per position, and over large
stretches that noise sits low enough to yield nothing at all. Those stretches
are the clearings between groves.

So the noise parameters are passed through to the mod rather than collapsed to
their mean, and `ColumnChance` reads the same field with the same formula at
paint time. Average the noise instead and you get a forest of uniform
thickness with no gaps anywhere, which is wrong in a way no density tuning can
fix.

### Selectors get flattened

A biome's tree layer is not a single feature, it is a selector whose children
are placed features, and each of those carries its own `count`,
`noise_based_count` and `in_square`. Minecraft runs that nesting once per
chunk, so the scatter happens once. Painting the group per column instead would
rerun the whole chunk-wide scatter from every chosen column, multiplying the
tree count roughly forty-fold and flinging trees onto neighbouring columns
whose ground was never checked, which is how they end up hanging a block in the
air.

So the generator resolves the selector itself and emits one layer per species,
carrying the biome's own weights. A child's own `rarity_filter` survives, since
that is a straight probability, but its `count` and `noise_based_count` do not:
those exist to scatter copies across a chunk, which is the painter's job.

### Spacing

Worldgen attempts far more trees than it plants, because each one that lands
blocks its neighbours by filling the space they needed. Painting column by
column lands a much higher share of its attempts, so a faithful attempt count
still produces trunks a block or two apart. Layers that plant trees therefore
share a minimum spacing, and it, not the attempt rate, is what limits density
inside a grove.

`ForestDensityTest` measures this on flat ground, where nothing thins the
result but the noise and the spacing, so the numbers are the densest a preset
can come out:

| spacing | columns with a tree | mean gap between trunks |
|---|---|---|
| 0 | 37.7% | 0.8 |
| 3 | 5.6% | 3.4 |
| 4 | 3.8% | 4.4 |
| 5 | 2.5% | 5.5 |
| **6 (default)** | **1.9%** | **6.5** |
| 8 | 1.2% | 8.4 |

A beech or fancy oak canopy is five to seven blocks across, so six is about
where trunks stop reading as a wall. Note that `scale` barely moves these
figures: once spacing binds, thinning the attempt rate just means fewer
attempts competing for the same slots.

### What counts as ground

The column walk stops at the first block it calls ground, so that rule decides
where everything lands. Ground means a block you cannot walk into, minus two
exceptions, and the walk falls straight through both:

- Wood and leaves. A canopy is the top of every column it covers, so counting
  it as ground plants the next layer in the branches of the last one.
- Ground cover, meaning grass, ferns, flowers, snow, anything replaceable or
  walk-through. A trunk is meant to replace those, not stand on them, so the
  walk carries on to the surface under them and the cover is cleared, up to the
  two blocks a large fern takes, before the feature runs.

Water is neither, so a pond is walked through to its bed and then turned down
there, which keeps trees out of the water.

On top of that the edit session refuses to write over wood at all. Vanilla
already checks before putting leaves on a block, but a few of its writes skip
that check, among them the rooted dirt a bending trunk drops beneath itself,
and Still Life's beeches and firs run several bending trunks from one spot.

### Why the leaves would not stay

Worldgen writes tree blocks with `UPDATE_KNOWN_SHAPE`, which tells the game not
to re-derive the leaves' decay distance. It matters because the distance a tree
hands its leaves is a polite fiction: `TreeFeature` seeds a flood fill from the
foliage itself, so the whole canopy comes out at distance 1 whether or not
there is a log within one block. Nothing ever checks, so nothing ever decays.

WorldEdit does not place features through `Level.setBlock`, so that flag is
dropped. Its own write path runs the shape updates anyway, and each one queues
a block tick on the leaf. The tick recomputes the distance honestly, counts
more than six steps to the nearest log through the gaps in the canopy, lands on
7, and a random tick drops the block. The ring outside it then recomputes
higher, and the tree strips itself bare over a few minutes.

So the session turns off the two side effects that run those shape passes,
`VALIDATION` and `NEIGHBORS`, which is what the flag meant. Everything else,
lighting included, stays on. The cost is that grass placed on a support that
later goes away will not pop off by itself, which a foliage pass does not care
about.

### Clearings

Minecraft rounds the noise count up, so a field that has sunk almost to its
floor still asks for one attempt rather than none. Spread over a whole
selection those stragglers fill in every gap, which is why a faithful reading
of the noise still gives ground with something on it everywhere. Counts in the
bottom 15% of a layer's range are therefore treated as empty.

How much open ground that actually carves is not covered by the tests. The
stand-in noise they use interpolates four lattice corners, which pulls values
toward the middle and understates how often real Perlin sits near its floor, so
the figure only means something measured in game.

### Known approximations

`noise_threshold_count` and any second noise field stacked on the first are
reduced to an average, using a uniform spread over [-1, 1] as a stand-in for
Perlin. Only the first noise field on a layer is reproduced exactly.

Two kinds of layer get skipped, because a one-pass surface painter cannot
reproduce them: cave decoration (`count_on_every_layer`), which has no single
surface, and features placed by scanning for blocks an earlier pass left behind
(`environment_scan`), such as the palm crowns that search upward for their own
trunks. Palm biomes therefore come out as bare trunks.

Vanilla placed features that the mod does not ship its own copy of are skipped
too, which is why mushrooms, pumpkins, sugar cane and vines are missing from
most presets. Add those by hand with `/foliage feature` if you want them.

## Regenerating

The committed `presets.json` was built from Still Life 0.1.1. Rerun this after
the mod updates, then rebuild:

```sh
./gen-presets.py ../../.uipack/jars/still-life-0.1.1.jar \
    -o src/main/resources/tfc_foliage/presets.json
cd ../.. && ./build-mod.sh
```

It takes several jars if you want to pull presets from more than one mod, and
`-n <namespace>` picks which mod's biomes to read.

## Building

`../../build-mod.sh` builds this along with the pack's other mods and drops the
jar in `overrides/server/mods/`. It compiles against `worldedit-core` from
EngineHub's maven, pinned to the 7.3.8 that the pack ships.
