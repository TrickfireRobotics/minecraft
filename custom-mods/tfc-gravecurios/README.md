# tfc-gravecurios

A small NeoForge mod that makes [Gravestone](https://modrinth.com/mod/gravestone-mod)
and [Curios](https://modrinth.com/mod/curios) agree with each other.

Gravestone sorts your main inventory, armour and offhand back into the exact
slots they came from when you empty a grave. It has no idea Curios exists, so
everything that was in a curio slot comes back as loose items in your pack and
you have to open the Curios menu and put your rings, belts and backpack on
again. This mod remembers the loadout and puts it back for you.

## How it works

Curios drops its items from `LivingDropsEvent` and empties each slot as it
goes, and Gravestone's own `PlayerDeathEvent` is fired from inside that same
event, so by the time anything grave-shaped happens the slots are already bare.
The snapshot therefore has to be taken a step earlier:

1. `LivingDeathEvent` walks every curio slot, normal and cosmetic, and records
   `(slot identifier, index, stack)` for each one that is occupied.
2. Gravestone's `PlayerDeathEvent` hands over the `Death` it just built, which
   is the first point the death's UUID exists. The snapshot gets filed under it
   in a `SavedData` on the overworld, because a grave outlives the session it
   was made in and anyone, not just its owner, can be the one to break it.
3. A mixin on `GraveStoneBlock.fillPlayerInventory` runs once the grave has
   handed everything back. It looks the snapshot up by death UUID, and for each
   remembered slot that is currently empty it pulls the matching stack back out
   of the inventory and equips it.

`fillPlayerInventory` is the one method every restore path funnels through:
breaking the grave, sneaking on it with `sneak_pickup`, and
`/gravestone restore`. Hooking it covers all three, and the method's return
value is the list of items that did not fit and are about to be dropped on the
floor, so a curio can be rescued from there too rather than bouncing off a full
pack.

Matching runs in two passes. The first wants the item back exactly as it went
in, components and all. The second accepts any stack of the same item, for the
case where something rewrote a stack's components on its way into the grave.
Doing it in that order means a one-of-a-kind curio claims its own slot before a
plainer match of the same item can take it.

Nothing is forced. A slot that already has something in it is left alone, which
is what you want when `keepCurios` or a drop rule kept that curio on your body.
An item that never made it into this grave, because it was destroyed on death
or somebody else grabbed it, is simply skipped. Anything that no longer passes
`CuriosApi.isStackValid` goes back to your inventory instead of being forced
into a slot it does not belong in. Snapshots are dropped after 30 days, so a
grave left standing longer than that still returns your items, just not the
arrangement.

## Build

```sh
./gradlew build          # from this directory
../../build-mod.sh       # or from the repo root, also copies the jar into overrides
```

`build-mod.sh` drops `tfc-gravecurios.jar` into `overrides/shared/mods/`, not
`client/mods` like the panorama mod and the datapack jars. This one has to be
on the server as well as the client, and `shared` is the only mods directory
that reaches both the `.mrpack` and a server built by `azalea server`.

Curios and Gravestone are pulled from Modrinth's Maven at the same version ids
`mods/curios.json` and `mods/gravestone-mod.json` pin, so the mod is always
compiled against exactly what the pack ships. Bump the two version ids at the
top of `build.gradle` when those get updated.

`./gradlew runServer` (or `runClient`) starts a dev instance with this mod plus
those two, which is enough to check that the mixin still applies.

## If Gravestone updates

The mixin is deliberately non-fatal: `require = 0` means that if
`fillPlayerInventory` is ever renamed or resignatured, the game still starts
and curios just stop being re-equipped, rather than the whole pack refusing to
load. That also means a silent break, so run `./gradlew runServer` with
`require = 1` after a Gravestone bump to confirm the injection still lands.
