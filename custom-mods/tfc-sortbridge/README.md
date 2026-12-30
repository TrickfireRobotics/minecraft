# tfc-sortbridge

A client-only NeoForge mod that makes Inventory Profiles Next and Sophisticated
Backpacks agree about backpacks that hold more than a vanilla stack per slot.
The IPN sort and move keys keep working with a stack upgrade in; what changes is
who carries them out.

## The problem

A stack upgrade raises a backpack's per-slot limit above the item's own max
stack size, so a slot can hold 128, 256 or more cobblestone.

IPN plans every one of its inventory actions on the client and then replays the
plan as container clicks. Its planner carries one max stack size per item type,
read off the item (`ItemType.maxCount` is `vanillaStack.maxStackSize`), and
never asks the slot what it will actually take. There is a comment in IPN's own
`DiffCalculator.kt` admitting the assumption:

> also assume that the slot always accept full stack for sake of simplicity

With a stack upgrade in, that assumption is false and the plan stops matching
what the server does with the clicks.

**Sorting** collapses in `SubTrackerActions.sortItems`: every stack over 64
counts as `overstacked`, so it is pulled out of the sort, the rest is packed
into 64s and padded out to the slot count, and the pinned stacks are inserted
back in by index afterwards. The goal list ends up longer than the inventory and
`writeTo` drops everything past the last slot. What reaches the server is
nothing at all, a "no room" message, or a run of clicks computed against a plan
that no longer matches the backpack: items in the wrong slots and left on the
cursor.

**Moving** breaks on the same arithmetic. IPN's model thinks the cursor can hold
at most 64 and that topping up a slot stops at 64, while the server merges up to
the real limit. The first time the server puts in more than the plan expected,
every click after it is working from a container state that no longer exists.
Both directions are affected: pulling a 128 stack out leaves 64 stuck on the
cursor the plan does not know about, and pushing into a half-full slot overfills
it.

## What this does

Only the planning is wrong, not the intent, so the two cases are handled
differently.

**Moves** keep everything IPN decided, which slots and which items, and give up
only the click plan. Each source slot gets one shift click, resolved server side
against the real limits, which is also half the packets IPN's own pickup and
place pairs would have sent. All four of IPN's variants carry over:

| IPN                              | here                                                  |
| -------------------------------- | ----------------------------------------------------- |
| move match (no modifier)         | shift click sources whose type the destination has     |
| move all (`MOVE_ALL_MODIFIER`)   | shift click every source slot                          |
| focus match (modifier or cursor) | shift click sources matching the hovered or held item  |
| refill (`MOVE_JUST_REFILL`)      | same as move match                                     |

Refill is the one approximation: it is meant to top up stacks the destination
already has without filling its empty slots, and a shift click cannot be told to
stop that early. The include-hotbar and ignore-durability settings and IPN's
locked slots are all read from IPN and respected, so the areas moved between are
the same ones IPN would have used.

A stack on the cursor goes into the destination first, the way IPN's own cursor
cleaning would have put it away, but in a single click into a slot that takes
all of it rather than by walking a cascade of slots: one click needs no plan to
be right, a cascade runs back into the same arithmetic. If no single slot has
room for the whole stack it stays on the cursor.

**Sorting** has no such primitive to fall back on, so it goes to
`StorageContainerMenuBase.sort()`, the storage's own sort. That also runs server
side, in one packet, and honours the no-sort and memory slots IPN knows nothing
about.

All of it is gated the same way:

- the open menu is a Sophisticated one (`StorageContainerMenuBase`, so this
  covers Sophisticated Storage too if it ever gets added)
- the storage actually holds more than a vanilla stack per slot, either because
  its base slot limit is above 64 or because something in it is stacked past its
  own max
- for sorting, that the sort was not aimed at the player inventory: IPN was not
  asked to force the player side, the screen is not hinted player-side-only, and
  with `SORT_AT_CURSOR` on, which it is by default, the mouse is not over a
  player slot

A backpack with no stack upgrade behaves exactly as it did, IPN's own planner
and custom rules and all. Nothing IPN does outside a stacked Sophisticated
screen is touched.

## Duplicate buttons

A Sophisticated screen draws its own sort, sort-by and two transfer buttons, and
IPN draws a sort button and a move button over the top of the same screen. Same
jobs, twice, and in a stacked backpack only one set of them works. So the
storage's own go:

- sort and sort-by come off through Sophisticated Core's own config,
  `sortButtonsPosition = "HIDDEN"` in `sophisticatedcore-client.toml`, which the
  pack ships as a default. Nothing in this mod enforces it, so anyone who wants
  them back can have them
- the two transfer buttons come off from here, since there is no config for
  them, and only while IPN is actually drawing its move button. Turn IPN's
  inventory buttons off and the storage's come back

With the sort-by button gone the order has to come from somewhere, so a diverted
sort points the storage at whatever IPN is set to sort by first: item name to
name, item id to mod, accumulated count descending to count. IPN's own default
grouping, raw id, count ascending and custom rules have nothing close enough in
the storage's four, and those leave it on whatever it was.

## What you give up in a stacked backpack

Sorting order becomes the backpack's own, one of name, mod, count or tags,
rather than the IPN sorting rule itself. The pack default of
`ACCUMULATED_COUNT_DESCENDING` maps onto count, so in practice it lands close,
but a custom rule does not survive the trip.

Sort in rows and sort in columns both come out as one flat sort, since the
storage has no grouping of its own to offer.

Where a moved stack lands is the backpack's choice rather than IPN's, since that
is what a shift click means. In practice that is the same slot it would have
picked, except that an open upgrade tab gets first refusal, exactly as it does
when you shift click by hand.

## Build

```sh
./gradlew build          # from this directory
../../build-mod.sh       # or from the repo root, also copies the jar into overrides
```

`build-mod.sh` drops `tfc-sortbridge.jar` into `overrides/client/mods/`, so
commit the source and the jar together.

`./gradlew runClient` starts a dev client, but an empty one is no use here:
copy `inventoryprofilesnext`, `libipn`, `kotlinforforge`, `sophisticatedcore`
and `sophisticatedbackpacks` out of a pack instance into `run-client/mods`
first, or just test in the instance itself.

## Maintenance

IPN and libIPN are compile-only dependencies pinned in `build.gradle` next to
Sophisticated Core, so the reads of `ModSettings`, `HintsManagerNG` and the
`IPN` access API are type checked rather than reflective. Bumping any of those
mods in the pack does not require rebuilding this one, but building against the
same release is how a breaking change turns into a build error instead of a
surprise in game.

The mixin targets `GeneralInventoryActions.doSort`, `doSortInRows`,
`doSortInColumns`, all `(AbstractContainerMenu, boolean, boolean)`, and
`doMoveMatch(boolean, boolean)` on IPN's Kotlin object. Those are IPN's public
entry points for both the keys and the GUI buttons and have been stable, but
they are still another mod's internals: if IPN renames or reshapes them, mixin
fails to apply and the client crashes on launch rather than failing quietly,
which is the point. Check here first after an IPN update.
