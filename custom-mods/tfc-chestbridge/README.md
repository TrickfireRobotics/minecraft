# tfc-chestbridge

A client-only NeoForge mod that stops Estrogen's chest feature from wearing a
chestplate Armor Hider has already hidden. Everything else about both mods stays
as it was.

## The problem

Estrogen's chest feature is a pair of extra cubes on the player model, drawn by
its own `BoobFeatureLayer`. So a chestplate reads as worn rather than clipped
through, the layer draws a second, matching chest piece on top of the feature in
the chestplate's armor texture, dye colour and trim. That is the right call on
its own, and it is why a leather chestplate dyed pink gives you a pink chest.

Armor Hider works a layer lower down. It hides armor by reaching into the
humanoid armor layer and the handful of other renderers it knows about, so the
chestplate itself goes. Estrogen's feature layer is not one of them, and it has
no idea the chestplate is not being drawn, so it keeps painting its own piece
from the equipped stack.

The result is the one thing that should not be on screen: with the chestplate
hidden, the chest piece is the only part of it still visible, floating in its dye
colour over a body wearing nothing.

Armor Hider does handle this, but only for [Wildfire's Female Gender
Mod](https://modrinth.com/mod/wildfire-gender-mod), through
`GenderLegacyLayerMixin` and `GenderPhysicsRelaxation`. There is no equivalent
for Estrogen, which is what this mod is.

## What this does

One injection, on `Boob.shouldShowArmor(Player)`. It returns false when Armor
Hider is hiding the chestplate for that player, and is otherwise left alone.

That one method is the gate every part of it goes through:

| Estrogen does                                       | when `shouldShowArmor` is false |
| --------------------------------------------------- | -------------------------------- |
| draws the armor chest piece in `BoobFeatureLayer`     | skipped                          |
| draws its trim over the top                          | skipped                          |
| skips the skin pass that the armor piece covers       | runs, so the bare feature is back |
| lets the plated-armor item tags hold physics still     | physics run as if unarmored      |

So the chest piece and its trim go away and the plain feature comes back in
their place, rather than leaving a hole where the armor was. Physics following
along is deliberate and matches what Armor Hider's `GenderPhysicsRelaxation`
does for Wildfire: a chestplate you cannot see should not hold anything still.

## What counts as hidden

The answer comes out of Armor Hider's own `SlotModification.of(name, CHEST,
stack)`, which is the same call its Wildfire compat makes, so every reason it has
for not hiding something is honoured without being restated here:

- a chestplate on the exclusion list keeps its chest piece
- another player keeps theirs if hiding is off for them, or off globally
- an elytra is resolved as an elytra, with the elytra opacity
- a combat fade brings the chest piece back in step with the chestplate
- any render rule a third mod registered through `ArmorHiderRenderApi` applies

Only a chestplate Armor Hider is drawing nothing of at all counts as hidden,
which is opacity below 0.05. A partly transparent chestplate keeps its chest
piece at full opacity, because Estrogen draws the piece through
`RenderType.armorCutoutNoCull`, a cutout pass with no alpha to fade. Matching a
50% chestplate would mean swapping Estrogen's render type, not setting a number.
Anyone on partial opacity rather than fully hidden is better served by Estrogen's
own `ChestFeature.armor` switch.

## Build

```sh
./gradlew build          # from this directory
../../build-mod.sh       # or from the repo root, also copies the jar into overrides
```

`build-mod.sh` drops `tfc-chestbridge.jar` into `overrides/client/mods/`, so
commit the source and the jar together.

`./gradlew runClient` starts a dev client, but an empty one proves nothing here:
copy `estrogen`, `cynosure`, `curios`, `armor-hider` and `eunomia` out of a pack
instance into `run-client/mods` first, or just test in the instance itself.

## Maintenance

Estrogen and Armor Hider are compile-only dependencies pinned in `build.gradle`,
alongside `eunomia` for the types Armor Hider's config classes inherit. Bumping
any of them in the pack does not require rebuilding this one, but building
against the same release is how a breaking change turns into a build error
instead of a surprise in game.

The mixin targets `Boob.shouldShowArmor(Player)`, a `@JvmStatic` member of
Estrogen's `Boob` object, with `injectors.defaultRequire` at 1. If Estrogen
renames or reshapes it, mixin fails to apply and the client crashes on launch
rather than failing quietly, which is the point. Check here first after an
Estrogen update, and check that `BoobFeatureLayer` and `PlayerModelMixin` still
route all three of the armor piece, the trim and the skin pass through it.

On the Armor Hider side the mod reads `SlotModification` and `PlayerNameUtil`,
neither of which is in its `api` package. They are what Armor Hider's own compat
mixins use, so they move with the compat layer rather than independently of it,
but they carry no stability promise. `AhRenderModificationApi`'s
`isSlotFullyHiddenForPlayer` is the published equivalent and wants an instance to
call it on; swap to it if these ever move.
