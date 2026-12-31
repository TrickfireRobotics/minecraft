# tfc-pickguard

A NeoForge mod for both sides that changes which hotbar slot middle click is
allowed to take. Tools go last, enchanted or not, and the Create wrench counts
as a tool.

## The problem

Pick block has to put the item somewhere. With a hotbar slot free it uses that,
and with the item already in the hotbar it just switches to it, so the question
only comes up when all nine slots are full of something else.

Vanilla answers it in `Inventory.getSuitableHotbarSlot`, scanning from the held
slot forward and wrapping:

1. the first empty slot
2. failing that, the first slot whose item is not enchanted
3. failing that, the slot already held

The only thing it asks about an item is whether it is enchanted, which in a
Create pack is close to the wrong question. A wrench, a drill, an extendo grip
and an unenchanted netherite pickaxe are all fair game, and a Protection I
leather cap is sacred. Build for a while with a full hotbar and the wrench is
gone, because it sat one slot ahead of where you were holding.

Two details make it worse than it sounds. In creative, if your inventory is
also full, the displaced item is destroyed outright rather than moved up. In
survival it survives, but it is swapped into whichever inventory slot the
picked item came from, so it is no longer where your hand expects it.

NeoForge routes step 2 through `Item.isNotReplaceableByPickAction`, which mods
can override, but the default is still `stack.isEnchanted()` and almost nothing
overrides it. In this pack exactly one mod does, AE2 Wireless Terminals.

## What this does

Same scan, same wrap, one more question. In order of preference:

1. an empty slot
2. something that is not a tool
3. a tool that is not enchanted and not a priority tool
4. the slot already held

So a full hotbar gives up cobblestone before it gives up a pickaxe, and gives up
a plain iron pickaxe before an Efficiency V one. Enchantments still break the
tie, they just no longer decide it on their own: an enchanted helmet is not a
tool and goes before any of them.

## What counts as a tool

Two item tags, both shipped with the mod as a built-in datapack:

| Tag                             | Ships with         | Meaning                                       |
| ------------------------------- | ------------------ | --------------------------------------------- |
| `#tfc_pickguard:tools`          | `#c:tools`         | replaced only once the hotbar holds nothing else |
| `#tfc_pickguard:priority_tools` | `#c:tools/wrench`  | ranks with the enchanted ones, enchantable or not |

`#c:tools` is NeoForge's own common tag and already pulls in the vanilla axes,
hoes, pickaxes, shovels and swords plus every `#c:tools/*` subtag, so the
Create wrench, the AE2 wrenches and network tool, Farmer's Delight knives,
Supplementaries' igniters and anything else that tags itself properly arrive
without being named here. Nothing in this mod mentions a mod id.

`priority_tools` exists because the Create wrench cannot be enchanted, so the
enchantment tier would never protect it, and in an all-tools hotbar it would be
the thing that goes. Both tags are additive, so anything else worth that
treatment is a datapack away rather than a rebuild:

```json
{
	"values": [
		"#c:tools/wrench",
		"create:potato_cannon"
	]
}
```

Two edits worth knowing about. Create Encased's recaser tags itself straight
into `#c:tools` rather than `#c:tools/wrench`, so it sits in the ordinary tool
tier even though it is a wrench in everything but name and cannot be enchanted
either; add it to `priority_tools` to put it next to the wrench. And dropping
`#c:armors` into `tools` is the obvious one if a spare helmet in the hotbar is
something that happens to you.

An item whose mod actually overrides `isNotReplaceableByPickAction` is still
asked, and a yes puts it in the priority tier. The override is checked by
looking at which class declares the method, so the inherited enchantment
default does not count; only a mod saying something specific about its own item
does. That is what keeps AE2's wireless terminals safe without naming them.

## Build

```sh
./gradlew build          # from this directory
../../build-mod.sh       # or from the repo root, also copies the jar into overrides
```

`build-mod.sh` drops `tfc-pickguard.jar` into `overrides/shared/mods/`, so
commit the source and the jar together.

## Both sides

The jar goes in `shared/mods` because the two pick-block paths run in different
places. Creative resolves the slot on the client in `Inventory.setPickedItem`;
everyone else sends a pick-item packet and the server resolves it in
`Inventory.pickSlot`, then sends the slots back. Both call
`getSuitableHotbarSlot`, and nothing else in the game does, so one mixin covers
both and neither side needs to know about the other. A client without the mod
on a server with it still gets the server's choice in survival.

## Maintenance

The mixin is `@Inject` at the head of `Inventory.getSuitableHotbarSlot`, which
means it replaces the body outright. Another mod injecting into the same method
would be the only real conflict, and nothing in the pack does today. It is
checked on launch rather than silently skipped, so a Minecraft update that
reshapes the method crashes the client instead of quietly handing the wrench
back to vanilla.

`isNotReplaceableByPickAction` and `IItemExtension` are NeoForge API. If a
NeoForge update moves the default implementation off that interface, the
reflective check stops finding it, every item reads as deciding for itself, and
wireless terminals and the like fall back to the enchantment answer. It fails
soft and in the direction of protecting more, not less.
