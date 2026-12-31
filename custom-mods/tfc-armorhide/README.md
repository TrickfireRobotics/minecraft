# tfc-armorhide

Hides worn armor on the player model, per slot, by each player's own choice.
Five things, each simply on or off: helmet, chestplate, leggings, boots, elytra.

This replaces [Zannagh's Armor Hider](https://modrinth.com/mod/zannaghs-armor-hider)
in the pack. That mod does far more than the pack wanted and the extra machinery
was the problem rather than the features: opacity resolution with partial
transparency and dithering, server-wide settings ORed with each player's own,
a replicated per-player config store with its own networking library, combat
detection, presets, exclusion lists and per-player overrides. Combat detection in
particular could not be turned off from the client it affected, because the
server-wide value is ORed in and defaults to on, so armor flashed back on every
hit whatever the player set. Five booleans and a relay do what the pack actually
uses.

## What it does

| Setting    | Hides                                                   |
| ---------- | ------------------------------------------------------- |
| Helmet     | a worn helmet, in `HumanoidArmorLayer`                  |
| Chestplate | a worn chestplate, and Estrogen's chest piece with it   |
| Leggings   | worn leggings                                           |
| Boots      | worn boots                                              |
| Elytra     | elytra wings, in `ElytraLayer`                          |

Hidden means not drawn at all, so the dyed layer, the trim and the glint go with
the piece rather than being left floating. There is no opacity: a piece is drawn
or it is not.

The chestplate and the elytra are separate settings even though they share the
chest slot, because they are different things to look at. The default is helmet
and elytra shown, chestplate, leggings and boots hidden.

### Estrogen

Estrogen draws its own chest piece over its chest feature, taking the texture,
dye colour and trim off the equipped chestplate, so a chestplate reads as worn
rather than clipped through. It has no idea the chestplate is not being drawn,
so without help the chest piece is the only part of a hidden chestplate still on
screen, in its dye colour.

Hiding the chestplate therefore turns off `Boob.shouldShowArmor`, which is the
one gate the armor model, its trim and the skin pass all go through. The piece
and the trim go, the bare feature comes back in their place, and physics follow
too, since Estrogen asks the same question before letting the plated-armor item
tags hold the feature still.

Estrogen is an optional dependency. Without it the mixin is never added at all,
see `AhMixinPlugin`.

## How it travels

Both sides are optional, which is the whole of the networking design.

The server is only a relay. It holds what each player last sent for as long as
they are connected, passes a change on to everyone else, and tells people to
forget a player who leaves. Nothing is written to disk: a client sends its
settings every time it joins, so the map rebuilds itself on every connect and
there is no stored copy that can go out of step with what a player actually has
set. That staleness is exactly how the old mod ended up showing people armor
they had hidden.

Looking a player up has one rule:

> a player whose settings never arrived is drawn by **your** settings

which covers both of the degraded cases without a special path for either:

- **a player without the mod** — nothing ever arrives for them, so they are
  drawn the way you have asked to see armor
- **a server without the mod** — nothing arrives for anyone, so everyone is, and
  the mod still works for you alone on a vanilla server

Payloads are registered with `optional()`, so a client without the mod joins a
server with it and the other way round. Every clientbound send is gated on
`NetworkRegistry.hasChannel` first, because sending an optional payload down a
connection that never negotiated the channel throws, and that is the common case
rather than an edge one.

## Settings

A row at the bottom of Options → Skin Customization, which is where the rest of
"what my character looks like" already lives. It opens a screen with the five
toggles and a live preview of your own player beside them.

The preview is the real local player entity drawn through the normal renderer,
not a mock-up, so it goes through the same layers and the same mixins as the
body everyone else sees. Flipping a toggle shows in it immediately, and whatever
you have equipped is what you are looking at. Drag to turn it round.

Settings live in `config/tfc-armorhide.json` as five booleans, written on every
change.

## Build

```sh
./gradlew build          # from this directory
../../build-mod.sh       # or from the repo root, also copies the jar into overrides
```

`build-mod.sh` drops `tfc-armorhide.jar` into `overrides/shared/mods/`, the only
mods directory that reaches both the `.mrpack` and a server built by azalea, so
commit the source and the jar together.

`./gradlew runServer` is a genuine test of the relay and of the dist split: a
dedicated server loading the mod without resolving a single client class is the
thing most likely to go wrong in this design. `./gradlew runClient` needs
`estrogen`, `cynosure` and `curios` copied into `run-client/mods` before the
Estrogen half does anything.

## Maintenance

Three of the four mixins target vanilla, so a Minecraft update is where they
break, not a mod update.

- `HumanoidArmorLayer.renderArmorPiece`, the twelve-argument one. The descriptor
  is spelled out because vanilla keeps a deprecated six-argument overload of the
  same name next to it, and NeoForge's six extra floats for animated armor
  models are what tell them apart.
- `ElytraLayer.render`, also spelled out: the generic bound leaves a synthetic
  bridge taking an `Entity` alongside the real method, and a name-only match
  would hit both and fail to apply.
- `SkinCustomizationScreen.addOptions`. The mixin extends `OptionsSubScreen` so
  that `list` is inherited rather than shadowed.
- `Boob.shouldShowArmor(Player)`, Estrogen's, added only when Estrogen is
  loaded and only on a client.

`injectors.defaultRequire` is 1, so any of these failing to resolve crashes on
launch rather than failing quietly, which is the point.

Armor from other mods that does not go through `HumanoidArmorLayer` is not
covered: GeckoLib armor, Mekanism's MekaSuit and anything rendered out of a
Curios slot each draw themselves. Nothing in the pack needs that today. An
elytra equipped through Elytra Slot rather than the chest slot is the one worth
checking after a pack change, since it may not reach `ElytraLayer`.
