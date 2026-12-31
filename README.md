<img src="https://github.com/TrickfireRobotics/minecraft/blob/main/public/icon.png?raw=true" alt="Modpack icon" width="20%" align="right">

# trickfirecraft

<!-- GITHUB_TAGS_START -->

[![NeoForge](https://img.shields.io/badge/NeoForge-21.1.268-f16436)](https://neoforged.net/) [![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-green?logo=minecraft)](https://www.minecraft.net/en-us/article/minecraft-java-edition-1-21-1) [![GitHub](https://img.shields.io/badge/GitHub-Repository-181717?logo=github&logoColor=white)](https://github.com/TrickfireRobotics/minecraft)

<!-- GITHUB_TAGS_END -->

The **NeoForge** modpack for the TrickFire Robotics Minecraft server. It is built around **Create** and most of its addon ecosystem, with `cc-tweaked` for anyone who would rather program their machines than build them, plus the usual performance and quality-of-life mods so it still runs on a laptop.

This modpack is built and managed by [**Azalea**](https://github.com/matejstastny/azalea), a `CLI` modpack manager tool.

## `Install`

#### [Prism Launcher](https://prismlauncher.org/)

1. Grab the latest `trickfirecraft-<version>-mc1.21.1.mrpack` from [Releases](https://github.com/TrickfireRobotics/minecraft/releases)
2. Click _Add Instance_ in the top left corner
3. Pick **Import** in the left sidebar and select the `.mrpack`

#### [Modrinth App](https://modrinth.com/app)

1. Download the same `.mrpack` from [Releases](https://github.com/TrickfireRobotics/minecraft/releases)
2. Open the app, then _Create new instance_ → **From file**

Each release ships two packs: the full one above, and `-client`, which leaves out the server-only mods. Either works for joining the server, the full one is only needed if you also want to host.

<!-- MODRINTH_REMOVE_START -->

## `Server`

Azalea can build a server straight from a release tag, so the server always matches what players have:

```sh
azalea server --source TrickfireRobotics/minecraft
```

## `Development`

| Script                    | What it does                                                               |
| ------------------------- | -------------------------------------------------------------------------- |
| `./pipx-install-tools.sh` | Installs the tools in `tools/` onto PATH with pipx, editable               |
| `./update-configs.sh`     | Pulls `options.txt` and `config/` back out of a Prism instance             |
| `./release.sh`            | Bumps the version from the `[Current]` changelog section, tags, and pushes |
| `./build-mod.sh`          | Builds the mods in `custom-mods/` and copies the jars into `overrides/`    |
| `./build-panorama.sh`     | Packs `panorama/` into a resource-only mod jar, run for you at export time |
| `./setup-bot.sh`          | Installs the Discord playtime widgets, with or without a checkout          |
| `mcbot run`               | Runs the Discord playtime widgets, see [`discord-bot`](discord-bot)        |

Mods are tracked as one `.json` per project under `mods/`, `resourcepacks/`, and `shaderpacks/`. Use `azalea add`, `azalea update`, and `azalea export` rather than editing those by hand.

### Configs

Updating the pack used to overwrite everyone's settings, because every config file was a hard override. [Config Manager](https://modrinth.com/mod/configmanager) now handles the half of them that are personal preference, so configs live in three places:

| Where                                       | Behaviour                                                                         |
| ------------------------------------------- | --------------------------------------------------------------------------------- |
| `overrides/client/config/modpack_defaults/` | Copied in only if the file is missing, so your own settings survive a pack update |
| `overrides/shared/config/`                  | Hard override, rewritten on every install and server build                        |
| `overrides/server/config/`                  | Server only, never shipped to clients                                             |

Paths inside `modpack_defaults/` are relative to the instance root, so `modpack_defaults/options.txt` becomes `options.txt` and `modpack_defaults/config/jade/jade.json` becomes `config/jade/jade.json`.

Keybinds, video settings, HUD layouts, minimap and REI config are defaults. Create's gameplay configs, worldgen, mixin and compat settings stay hard overrides so nobody can desync from the server. `./update-configs.sh` sorts files into the right bucket and sends anything it does not recognise to `overrides/shared/config/`, so a new Create addon's `-server.toml` reaches the server without being added to a list first.

A few server configs cannot come from a player's instance at all, because the settings that matter only exist server side. Those are listed in `SERVER_HAND_WRITTEN` in `./update-configs.sh`, which stashes them across the rebuild instead of pulling them from Prism. Edit them by hand in `overrides/server/config/`. `DistantHorizons.toml` is there for its `[server]` and `[common]` sections; the `[client]` half is shipped separately as a player default.

To push a changed default to people who already have the file, drop an empty `CONFIG_MANAGER_UPDATE_FLAG` into `overrides/client/config/` for that release. Config Manager overwrites the files the pack ships, leaves everything else alone, and deletes the flag. Remember to remove it again afterwards.

`options.txt` used to be the hole in that. It holds the enabled resource pack list alongside every keybind and video setting, so turning a resource pack on meant rewriting the whole file and resetting everyone's settings, or asking people to do it by hand. Resource pack changes go in `azalea.json` now, keyed by the release they ship in:

```json
"options": {
    "resourcepacks": [
        { "version": "1.7.1", "disable": ["The Pond Panorama.zip"] }
    ]
}
```

Azalea compiles that into `config/azalea/options.json` inside the export, and `tfc-packcheck` applies each entry once, to the list already sitting in the player's `options.txt`, then records the release in `config/packcheck-applied.json`. Nothing else in the file is touched and nobody gets the same change twice, so a pack somebody turned back off stays off.

`position` defaults to `top`, the top of the pack screen, where the pack beats every other one; `bottom` puts it just above vanilla assets where everything beats it. `disable` takes packs back out of the list. Entries stay in `azalea.json` for good rather than being deleted after the release, so somebody updating from three versions back still gets every change they missed, oldest first.

Fresh installs still get their list from `modpack_defaults/options.txt`, which Config Manager copies in before anyone has an `options.txt` at all, so a resource pack that should ship enabled wants adding in both places.

### Title screen panorama

[`custom-mods/tfc-panorama`](custom-mods/tfc-panorama) adds `/panorama`, which captures the six cubemap faces the title screen needs from wherever you are standing, shaders and all, and writes them to `resourcepacks/<name>.zip` so you can turn it on and look at it. See the [mod's README](custom-mods/tfc-panorama/README.md) for how to take a good one.

The one the pack ships lives in [`panorama/`](panorama), exactly as the command wrote it. `./build-panorama.sh` repacks it into a resource-only mod jar at export time, which is the only reason it is a mod rather than the resource pack it started as: a mod's assets are always on and need no entry in `options.txt`, so changing the panorama never has to touch the file that holds everyone's keybinds. Mod assets sit above vanilla and below every resource pack, so anyone who wants a different panorama still just enables one.

To replace it, run `/panorama`, look at it, then copy the zip over `panorama/tfc-panorama.zip`. Nothing else changes, and the jar is built fresh on every export rather than committed.

### Playtime and AFK

[`custom-mods/tfc-playtime`](custom-mods/tfc-playtime) is a server-only mod that counts how long people actually play rather than how long they are connected. Fifteen minutes without looking around or touching anything and the clock stops, their name greys out in the player list, and `/playtime` reflects it. Nothing else about the name changes, so Show Your Identity keeps drawing pronouns and flags where it always did.

It writes `world/data/tfc_playtime.json` with everyone's totals plus who is online and who is away. That one file is the whole interface: [`discord-bot`](discord-bot) reads it to keep two Discord widgets up to date, and the dashboard reads it for its leaderboard. Neither needs RCON or the Mojang API.

The bot is not part of the server build, so there is nothing to copy onto the server and `azalea server update` never touches it. `./setup-bot.sh` installs it from GitHub when run somewhere without a checkout, which is the normal case on the server itself. See [`discord-bot/README.md`](discord-bot/README.md) for the whole flow.

After the first install it keeps itself current: a push to `main` that touches `discord-bot/` runs the `Deploy bot` workflow on the server's own Actions runner, which installs that commit and restarts the service.

### Version check

[`custom-mods/tfc-packcheck`](custom-mods/tfc-packcheck) ships on both sides and keeps versions honest. On launch it checks the GitHub releases for a newer pack and says so over the title screen; on join the server turns away anyone whose pack version does not match its own, with a message in plain English rather than a list of mods.

`X.Y` has to match, the patch is free, so `1.4.0` and `1.4.7` can play together but `1.4.0` and `1.5.0` cannot. Release anything that changes what the server expects of a client as a minor bump, and configs or mod version bumps as a patch.

Both sides read the version out of `overrides/shared/config/packcheck.toml`, which `./release.sh` writes and the release workflow checks against the tag. Nothing to maintain by hand, but do not edit it by hand either.

The same mod applies the resource pack changes from `azalea.json` described under [Configs](#configs), since it already ships on both sides and already knows which release an instance is on.

### Backpack sorting

[`custom-mods/tfc-sortbridge`](custom-mods/tfc-sortbridge) is a client-only mod that settles an argument between Inventory Profiles Next and Sophisticated Backpacks. IPN plans its sorting and moving on the client and replays the plan as clicks, with one max stack size per item type taken from the item itself, so a stack upgrade that lets a slot hold 128 or 256 breaks the plan: a sort does nothing, says "no room", or scatters items, and a move overfills a slot and then works from a container state that no longer exists.

For a backpack holding more than a vanilla stack per slot, the bridge sends the sort to the backpack's own server-side sorter, and carries out IPN's moves as one shift click per source slot, which the server resolves against the real limits. Which slots and which items a move covers is still IPN's decision, down to the include-hotbar modifier and locked slots. Backpacks without a stack upgrade are untouched and still go through IPN, custom rules and all.

The same mod also clears up the duplicate buttons on those screens. IPN and Sophisticated both draw sort and transfer buttons over a backpack, so the backpack's own come off: sort and sort-by through `sortButtonsPosition = "HIDDEN"` in the shipped `sophisticatedcore-client.toml`, the two transfer buttons from the mod, and only while IPN is actually drawing its move button. IPN's regular sort button is a shipped default again to make up for it; the in-rows and in-columns ones stay off, on the keys only, as they were.

The trade is that a stacked backpack sorts by one of the backpack's four orders rather than by the IPN rule, though a diverted sort does point it at the closest match to whatever IPN is set to. See the [mod's README](custom-mods/tfc-sortbridge/README.md) for the rest of the detail and for what to check after an IPN update.

### Hiding armor

[`custom-mods/tfc-armorhide`](custom-mods/tfc-armorhide) hides worn armor on the player model, per slot, by each player's own choice. Five things, each simply on or off: helmet, chestplate, leggings, boots, elytra. The settings are a row at the bottom of Options → Skin Customization, which opens a screen with the toggles and a live preview of your own player beside them. The default is helmet and elytra shown, the rest hidden.

It replaces Zannagh's Armor Hider, which did far more than the pack used and whose extra machinery was the problem rather than the features. Its combat detection could not be turned off from the client it affected, because the server-wide value is ORed with each player's own and defaults to on, so armor flashed back on every hit whatever anyone set. Opacity, presets, exclusion lists and the replicated config store went with it, and `eunomia` with that, since nothing else needed it.

Both sides are optional. The server is only a relay: it holds what each player last sent while they are connected and passes changes on, so people see each other the way they asked to be seen. Nothing is stored on disk, because a client sends its settings on every join and a saved copy is exactly how the old mod ended up showing people armor they had hidden. A player whose settings never arrived is drawn by your own settings, which covers both a player without the mod and a whole server without it.

Hiding the chestplate also takes away the chest piece Estrogen draws over its chest feature from the equipped chestplate, which would otherwise be the only part of a hidden chestplate still on screen, in its dye colour. See the [mod's README](custom-mods/tfc-armorhide/README.md) for the rest and for what to check after a Minecraft or Estrogen update.

### Pick block

[`custom-mods/tfc-pickguard`](custom-mods/tfc-pickguard) ships on both sides and decides which hotbar slot middle click is allowed to take when every slot is full. Vanilla asks one question, is the item enchanted, which in a Create pack is close to the wrong one: the wrench, the drill and an unenchanted netherite pickaxe are all fair game, and a Protection I leather cap is sacred. Build for a while with a full hotbar and the wrench is the thing that goes.

The order is now an empty slot, then anything that is not a tool, then a tool that is not enchanted, then the slot you are holding. So cobblestone goes before a pickaxe and a plain pickaxe goes before an Efficiency V one. What counts as a tool is the `#tfc_pickguard:tools` tag, shipped as `#c:tools`, so the Create wrench, the AE2 wrenches and network tool and Farmer's Delight knives all arrive without being named; `#tfc_pickguard:priority_tools` is the wrench tier, for tools that rank with the enchanted ones because they cannot be enchanted at all. Both are plain item tags, so adding to either is a datapack rather than a rebuild.

An item whose own mod explicitly asks not to be replaced, which in this pack means AE2's wireless terminals, still gets its way. See the [mod's README](custom-mods/tfc-pickguard/README.md) for how that is told apart from the inherited default.

### Unlit surfaces

[`custom-mods/tfc-spawnguard`](custom-mods/tfc-spawnguard) keeps the world from spawning mobs on the blocks in `#tfc_spawnguard:no_mob_spawn`, which ships holding the three Diesel Generators asphalt blocks. A runway or an apron is then empty at night with nothing on it, which matters because the usual answer, light the whole thing, is the one an airport cannot have: lights sit in the surface and planes sit on top of it.

Whether a block can be spawned on is decided in code, in each block's `isValidSpawn`, which is why leaves, glass and magma are safe and nothing can be configured about any of it. The tag is the part that was missing, so adding a block is a datapack rather than a rebuild.

Only the spawns the world does on its own are blocked: the natural cycle, chunk generation, patrols and zombie reinforcements. Spawners, spawn eggs, breeding, raids and structure mobs all still work on asphalt, and nothing stops a mob walking onto it. See the [mod's README](custom-mods/tfc-spawnguard/README.md) for the hook it uses and what to check after a Diesel Generators update.

### Coloured asphalt

[`custom-mods/tfc-asphalt`](custom-mods/tfc-asphalt) adds asphalt in the sixteen dye colours, block, slab and stairs each, cut from plain asphalt on a stonecutter at the usual rates and cut back to plain the same way. No dye is involved and there is no new recipe to learn: put any asphalt in a stonecutter and the colours are the list. They keep asphalt's speed boost and its place in `#tfc_spawnguard:no_mob_spawn`, take the dye's map colour so an airport reads on a map, and sit in the Diesel Generators creative tab next to the black one.

The textures are the Diesel Generators asphalt tinted with the repo's own [`dye`](tools/dye) tool, each one a dye colour at 80% of its Oklab lightness, which keeps the family darker and grainier than concrete. `custom-mods/tfc-asphalt/tint-textures.sh` regenerates all sixteen from their jar, so a change on their side is one command rather than sixteen edits. See the [mod's README](custom-mods/tfc-asphalt/README.md) for the recipe tags and what to check after a Diesel Generators update.

These are real blocks, so the mod ships on both sides and a client without it cannot join a server with it. Release it as a minor bump.

<!-- MODRINTH_REMOVE_END -->

## `Contents`

This is the list of content with links and versions. Most of it comes from `Modrinth`, but some from `Vanilla Tweaks` or other places.

<details>
<summary><b>Modrinth content</b></summary>

<!-- AZALEA_MODLIST_START -->

| Name                                                                                                              | Type         | Side   | Version                        |
| ----------------------------------------------------------------------------------------------------------------- | ------------ | ------ | ------------------------------ |
| [3dskinlayers](https://modrinth.com/project/3dskinlayers)                                                         | mod          | client | 1.12.0                         |
| [accelerated-decay](https://modrinth.com/project/accelerated-decay)                                               | mod          | both   | 21.1.1                         |
| [advanced-core-info](https://modrinth.com/project/advanced-core-info)                                             | mod          | both   | 1.21.1-1.7.0                   |
| [advanced-loot-info](https://modrinth.com/project/advanced-loot-info)                                             | mod          | both   | 1.21.1-3.0.0                   |
| [advancedperipherals](https://modrinth.com/project/advancedperipherals)                                           | mod          | both   | 1.21.1-0.8.3a                  |
| [ae2](https://modrinth.com/project/ae2)                                                                           | mod          | both   | 19.2.20                        |
| [almostunified](https://modrinth.com/project/almostunified)                                                       | mod          | both   | 1.21.1-1.5.1+neoforge          |
| [another-furniture](https://modrinth.com/project/another-furniture)                                               | mod          | both   | 4.0.3                          |
| [appflux](https://modrinth.com/project/appflux)                                                                   | mod          | both   | 1.21-2.1.5-neoforge            |
| [appleskin](https://modrinth.com/project/appleskin)                                                               | mod          | both   | 3.0.9+mc1.21                   |
| [applied-energistics-2-wireless-terminals](https://modrinth.com/project/applied-energistics-2-wireless-terminals) | mod          | both   | 19.6.1                         |
| [architectury-api](https://modrinth.com/project/architectury-api)                                                 | mod          | both   | 13.0.12+neoforge               |
| [athena-ctm](https://modrinth.com/project/athena-ctm)                                                             | mod          | client | 4.0.6                          |
| [attributefix](https://modrinth.com/project/attributefix)                                                         | mod          | both   | 21.1.3                         |
| [azimuth-api](https://modrinth.com/project/azimuth-api)                                                           | mod          | both   | 1.4.10                         |
| [badoptimizations](https://modrinth.com/project/badoptimizations)                                                 | mod          | client | 3.0.1                          |
| [badpackets](https://modrinth.com/project/badpackets)                                                             | mod          | both   | neo-0.8.2                      |
| [baguettelib](https://modrinth.com/project/baguettelib)                                                           | mod          | server | 2.0.9                          |
| [balm](https://modrinth.com/project/balm)                                                                         | mod          | both   | 21.0.68+neoforge-1.21.1        |
| [beautify](https://modrinth.com/project/beautify)                                                                 | mod          | both   | 2.0.2                          |
| [bellsandwhistles](https://modrinth.com/project/bellsandwhistles)                                                 | mod          | both   | v0.4.7-1.21.1                  |
| [better-advancements](https://modrinth.com/project/better-advancements)                                           | mod          | client | 0.4.3.21                       |
| [better-modlist](https://modrinth.com/project/better-modlist)                                                     | mod          | client | 21.1.5                         |
| [better-stats](https://modrinth.com/project/better-stats)                                                         | mod          | both   | 3.13.9+neoforge-1.21.1-rev.1   |
| [betterf3-spark-module](https://modrinth.com/project/betterf3-spark-module)                                       | mod          | both   | 5.0.0                          |
| [betterf3](https://modrinth.com/project/betterf3)                                                                 | mod          | client | 11.0.3                         |
| [bettertabinfo](https://modrinth.com/project/bettertabinfo)                                                       | mod          | client | 2.3.0+1.21.1-neoforge          |
| [bookshelf-lib](https://modrinth.com/project/bookshelf-lib)                                                       | mod          | both   | 21.1.81                        |
| [c2me-neoforge](https://modrinth.com/project/c2me-neoforge)                                                       | mod          | both   | 0.4.0-alpha.0.124+1.21.1       |
| [caelus](https://modrinth.com/project/caelus)                                                                     | mod          | both   | 7.0.1+1.21.1                   |
| [cc-tweaked](https://modrinth.com/project/cc-tweaked)                                                             | mod          | both   | 1.123.0                        |
| [cccbridge](https://modrinth.com/project/cccbridge)                                                               | mod          | both   | 1.7.3                          |
| [cerulean-advancements](https://modrinth.com/project/cerulean-advancements)                                       | mod          | server | 2.0.0+1.21.1-neoforge          |
| [chat-heads](https://modrinth.com/project/chat-heads)                                                             | mod          | client | 0.15.9                         |
| [chatanimation](https://modrinth.com/project/chatanimation)                                                       | mod          | client | 1.3.6+neoforge-1.21            |
| [cherished-worlds](https://modrinth.com/project/cherished-worlds)                                                 | mod          | client | 10.1.1+1.21.1                  |
| [chipped](https://modrinth.com/project/chipped)                                                                   | mod          | both   | 4.0.2                          |
| [chunky](https://modrinth.com/project/chunky)                                                                     | mod          | both   | 1.4.23                         |
| [cloth-config](https://modrinth.com/project/cloth-config)                                                         | mod          | both   | 15.0.166+neoforge              |
| [collective](https://modrinth.com/project/collective)                                                             | mod          | both   | 1.21.1-9.13-fabric+forge+neo   |
| [comforts](https://modrinth.com/project/comforts)                                                                 | mod          | both   | 9.0.5+1.21.1                   |
| [companion](https://modrinth.com/project/companion)                                                               | mod          | server | 6.3.1+neoforge                 |
| [complementary-reimagined](https://modrinth.com/project/complementary-reimagined)                                 | shader       | client | r5.10.1                        |
| [configmanager](https://modrinth.com/project/configmanager)                                                       | mod          | both   | 1.0.1                          |
| [connector](https://modrinth.com/project/connector)                                                               | mod          | both   | 2.0.0-beta.17+1.21.1           |
| [constant-music](https://modrinth.com/project/constant-music)                                                     | mod          | client | 1.1.5-neoforge+1.21.1          |
| [continents](https://modrinth.com/project/continents)                                                             | mod          | both   | 1.1.14                         |
| [continuity](https://modrinth.com/project/continuity)                                                             | mod          | client | 3.0.0+1.21.neoforge            |
| [contraption-lights](https://modrinth.com/project/contraption-lights)                                             | mod          | both   | 1.6.3                          |
| [controlling](https://modrinth.com/project/controlling)                                                           | mod          | client | 19.0.7                         |
| [copycats-plus-aeronautics-weight](https://modrinth.com/project/copycats-plus-aeronautics-weight)                 | mod          | both   | 1.1.1                          |
| [copycats](https://modrinth.com/project/copycats)                                                                 | mod          | both   | 3.0.11+mc.1.21.1-neoforge      |
| [coroutil](https://modrinth.com/project/coroutil)                                                                 | mod          | both   | 1.21.0-1.3.8                   |
| [craft-config](https://modrinth.com/project/craft-config)                                                         | mod          | client | 1.1.12+1.21.1-neoforge         |
| [crash-assistant](https://modrinth.com/project/crash-assistant)                                                   | mod          | client | 1.11.12                        |
| [create-aeronautics-compatability](https://modrinth.com/project/create-aeronautics-compatability)                 | mod          | both   | 1.1.3                          |
| [create-aeronautics-lift-patch](https://modrinth.com/project/create-aeronautics-lift-patch)                       | mod          | both   | 1.1.0                          |
| [create-aeronautics-transmission-linkage](https://modrinth.com/project/create-aeronautics-transmission-linkage)   | mod          | both   | 0.2.9                          |
| [create-aeronautics](https://modrinth.com/project/create-aeronautics)                                             | mod          | both   | 1.3.3+mc1.21.1                 |
| [create-applied-kinetics](https://modrinth.com/project/create-applied-kinetics)                                   | mod          | both   | 1.5.6-1.21.1                   |
| [create-ballast](https://modrinth.com/project/create-ballast)                                                     | mod          | both   | 0.1.1                          |
| [create-big-cannons](https://modrinth.com/project/create-big-cannons)                                             | mod          | both   | 5.11.7                         |
| [create-bits-n-bobs](https://modrinth.com/project/create-bits-n-bobs)                                             | mod          | both   | 2.3.5                          |
| [create-cafe](https://modrinth.com/project/create-cafe)                                                           | mod          | server | 1.4.3                          |
| [create-central-kitchen](https://modrinth.com/project/create-central-kitchen)                                     | mod          | both   | 2.6.2b                         |
| [create-compatible-storage](https://modrinth.com/project/create-compatible-storage)                               | mod          | both   | 2.14.0-mc1.21.1-neoforge       |
| [create-connected](https://modrinth.com/project/create-connected)                                                 | mod          | both   | 1.3.4-mc1.21.1                 |
| [create-deco](https://modrinth.com/project/create-deco)                                                           | mod          | both   | 2.2.0                          |
| [create-design-n-decor](https://modrinth.com/project/create-design-n-decor)                                       | mod          | both   | 2.2b                           |
| [create-diesel-generators](https://modrinth.com/project/create-diesel-generators)                                 | mod          | both   | 1.21.1-1.3.16                  |
| [create-dragons-plus](https://modrinth.com/project/create-dragons-plus)                                           | mod          | both   | 1.11.10                        |
| [create-electro-energetics](https://modrinth.com/project/create-electro-energetics)                               | mod          | both   | 1.21.1-1.1.5                   |
| [create-encased](https://modrinth.com/project/create-encased)                                                     | mod          | both   | 1.21.1-1.10.1-fix1             |
| [create-enchantment-industry](https://modrinth.com/project/create-enchantment-industry)                           | mod          | both   | 2.5.5                          |
| [create-estrogen](https://modrinth.com/project/create-estrogen)                                                   | mod          | both   | 2.0.0+1.21.1-neoforge          |
| [create-fast-schematic-cannon](https://modrinth.com/project/create-fast-schematic-cannon)                         | mod          | both   | 1.21.1-2.6.5-neoforge          |
| [create-framed](https://modrinth.com/project/create-framed)                                                       | mod          | both   | 1.8.2+1.21.1                   |
| [create-goggles](https://modrinth.com/project/create-goggles)                                                     | mod          | both   | 6.1.1                          |
| [create-pattern-schematics](https://modrinth.com/project/create-pattern-schematics)                               | mod          | both   | 2.0.10                         |
| [create-power-loader](https://modrinth.com/project/create-power-loader)                                           | mod          | both   | 2.0.5-mc1.21.1                 |
| [create-propulsion-simulated](https://modrinth.com/project/create-propulsion-simulated)                           | mod          | both   | 2.1                            |
| [create-radars](https://modrinth.com/project/create-radars)                                                       | mod          | both   | 5.1.3-1.21.1                   |
| [create-railways-navigator](https://modrinth.com/project/create-railways-navigator)                               | mod          | both   | 0.10.2-beta+1.21.1-neoforge    |
| [create-simulated-additions](https://modrinth.com/project/create-simulated-additions)                             | mod          | both   | 0.2.3                          |
| [create-smart-bounds](https://modrinth.com/project/create-smart-bounds)                                           | mod          | client | 1.1.0                          |
| [create-sophisticated-backpacks-compat](https://modrinth.com/project/create-sophisticated-backpacks-compat)       | mod          | both   | 1.0                            |
| [create-steam-n-rails-1.21.1](https://modrinth.com/project/create-steam-n-rails-1.21.1)                           | mod          | both   | 0.3.0-beta.2+neoforge-mc1.21.1 |
| [create-stock-bridge](https://modrinth.com/project/create-stock-bridge)                                           | mod          | both   | 1.21.1-0.2.0                   |
| [create-threaded-trains](https://modrinth.com/project/create-threaded-trains)                                     | mod          | server | 1.21.1-1.0.0                   |
| [create-totem-factory](https://modrinth.com/project/create-totem-factory)                                         | mod          | both   | 1.1.2+mc1.21.1-NeoForge        |
| [create-train-parts](https://modrinth.com/project/create-train-parts)                                             | mod          | both   | 0.7.1                          |
| [create-trimmed](https://modrinth.com/project/create-trimmed)                                                     | mod          | both   | 1.0.1                          |
| [create-ultimate-factory](https://modrinth.com/project/create-ultimate-factory)                                   | mod          | both   | 2.2.4                          |
| [create-vibrant-vaults](https://modrinth.com/project/create-vibrant-vaults)                                       | mod          | both   | 0.3.2                          |
| [create-wings-plus](https://modrinth.com/project/create-wings-plus)                                               | mod          | both   | 1.4.5                          |
| [create](https://modrinth.com/project/create)                                                                     | mod          | both   | 6.0.10+mc1.21.1                |
| [createaddition](https://modrinth.com/project/createaddition)                                                     | mod          | both   | neoforge-1.21.1-1.7.2          |
| [createaddoncompatibility](https://modrinth.com/project/createaddoncompatibility)                                 | mod          | both   | 1.0.0                          |
| [curios](https://modrinth.com/project/curios)                                                                     | mod          | both   | 9.6.1+1.21.1                   |
| [cut-through](https://modrinth.com/project/cut-through)                                                           | mod          | client | v21.1.0-1.21.1-NeoForge        |
| [cynosure](https://modrinth.com/project/cynosure)                                                                 | mod          | both   | 1.0.7-neoforge                 |
| [discordpresence](https://modrinth.com/project/discordpresence)                                                   | mod          | client | 1.6.2+1.21.1-neoforge          |
| [distanthorizons](https://modrinth.com/project/distanthorizons)                                                   | mod          | both   | 3.5.0-1.21.1                   |
| [distraction-free-recipes](https://modrinth.com/project/distraction-free-recipes)                                 | mod          | client | 2.0.0+1.21.1-neoforge          |
| [dragonlib](https://modrinth.com/project/dragonlib)                                                               | mod          | both   | 3.1.2+1.21.1-neoforge          |
| [dynamic-fps](https://modrinth.com/project/dynamic-fps)                                                           | mod          | client | 3.11.4                         |
| [elytra-slot](https://modrinth.com/project/elytra-slot)                                                           | mod          | both   | 9.0.2+1.21.1                   |
| [emi-create-schematics](https://modrinth.com/project/emi-create-schematics)                                       | mod          | client | 1.1.1                          |
| [emi-enchanting](https://modrinth.com/project/emi-enchanting)                                                     | mod          | client | 0.1.2+1.21+neoforge            |
| [emi-loot](https://modrinth.com/project/emi-loot)                                                                 | mod          | both   | 0.7.10+1.21+neoforge           |
| [emi-trades-reborn](https://modrinth.com/project/emi-trades-reborn)                                               | mod          | client | 2.0.0+neoforge                 |
| [emi](https://modrinth.com/project/emi)                                                                           | mod          | both   | 1.1.24+1.21.1+neoforge         |
| [emiffect](https://modrinth.com/project/emiffect)                                                                 | mod          | client | 2.1.6+mc1.21.1                 |
| [emilink](https://modrinth.com/project/emilink)                                                                   | mod          | both   | 1.1.13                         |
| [entityculling](https://modrinth.com/project/entityculling)                                                       | mod          | client | 1.12.3                         |
| [escalated](https://modrinth.com/project/escalated)                                                               | mod          | both   | 1.3.2                          |
| [estrogen](https://modrinth.com/project/estrogen)                                                                 | mod          | both   | 6.0.13+1.21.1-neoforge         |
| [euphoria-patches](https://modrinth.com/project/euphoria-patches)                                                 | mod          | client | 1.11.8-r5.10.1-neoforge        |
| [extended-ae](https://modrinth.com/project/extended-ae)                                                           | mod          | both   | 1.21-2.2.35-neoforge           |
| [extra-mod-integrations](https://modrinth.com/project/extra-mod-integrations)                                     | mod          | client | 1.0.3+1.21.1.neoforge          |
| [fancy-crops](https://modrinth.com/project/fancy-crops)                                                           | resourcepack | client | 1.3                            |
| [fancy-entity-renderer](https://modrinth.com/project/fancy-entity-renderer)                                       | mod          | client | 0.4.9                          |
| [fancymenu](https://modrinth.com/project/fancymenu)                                                               | mod          | both   | 3.11.2-1.21.1-neoforge         |
| [farmers-delight](https://modrinth.com/project/farmers-delight)                                                   | mod          | both   | 1.21.1-1.3.4                   |
| [fast-better-grass](https://modrinth.com/project/fast-better-grass)                                               | resourcepack | client | 26.2                           |
| [fastasyncbackups](https://modrinth.com/project/fastasyncbackups)                                                 | mod          | server | 1.0.0                          |
| [fastfurnace](https://modrinth.com/project/fastfurnace)                                                           | mod          | both   | 1.21.1-9.0.1                   |
| [ferrite-core](https://modrinth.com/project/ferrite-core)                                                         | mod          | both   | 7.0.3-neoforge                 |
| [fire-spread-tweaks](https://modrinth.com/project/fire-spread-tweaks)                                             | mod          | server | 1.21.1-3.0-fabric+forge+neo    |
| [flerovium](https://modrinth.com/project/flerovium)                                                               | mod          | client | 1.2.1                          |
| [forgified-fabric-api](https://modrinth.com/project/forgified-fabric-api)                                         | mod          | both   | 0.116.15+2.3.6+1.21.1          |
| [freecam](https://modrinth.com/project/freecam)                                                                   | mod          | client | 1.3.0+mc1.21.1                 |
| [fzzy-config](https://modrinth.com/project/fzzy-config)                                                           | mod          | both   | 0.7.7+fix1+1.21+neoforge       |
| [glodium](https://modrinth.com/project/glodium)                                                                   | mod          | both   | 1.21-2.2-neoforge              |
| [gravestone-mod](https://modrinth.com/project/gravestone-mod)                                                     | mod          | both   | neoforge-1.21.1-1.0.40         |
| [gravestone-x-curios-api-compat](https://modrinth.com/project/gravestone-x-curios-api-compat)                     | mod          | server | 4.2.1                          |
| [guideme](https://modrinth.com/project/guideme)                                                                   | mod          | both   | 21.1.22                        |
| [guys-armor-hud](https://modrinth.com/project/guys-armor-hud)                                                     | mod          | client | 1.1.1+mc1.21.1-neoforge        |
| [handcrafted](https://modrinth.com/project/handcrafted)                                                           | mod          | both   | 4.0.3                          |
| [hypertube](https://modrinth.com/project/hypertube)                                                               | mod          | both   | 0.6.1                          |
| [immediatelyfast](https://modrinth.com/project/immediatelyfast)                                                   | mod          | client | 1.6.16+1.21.1-neoforge         |
| [interiors](https://modrinth.com/project/interiors)                                                               | mod          | both   | 0.6.1                          |
| [inventory-profiles-next](https://modrinth.com/project/inventory-profiles-next)                                   | mod          | client | neoforge-1.21.1-2.2.5          |
| [iris](https://modrinth.com/project/iris)                                                                         | mod          | client | 1.8.14-beta.1+1.21.1-neoforge  |
| [item-obliterator](https://modrinth.com/project/item-obliterator)                                                 | mod          | both   | 2.3.0                          |
| [ixeris](https://modrinth.com/project/ixeris)                                                                     | mod          | client | 4.7.1+1.21.1-neoforge          |
| [jade-addons-forge](https://modrinth.com/project/jade-addons-forge)                                               | mod          | both   | 6.1.2+neoforge                 |
| [jade-sable-compat](https://modrinth.com/project/jade-sable-compat)                                               | mod          | client | 1.3.0                          |
| [jade](https://modrinth.com/project/jade)                                                                         | mod          | both   | 15.11.0+neoforge               |
| [jamlib](https://modrinth.com/project/jamlib)                                                                     | mod          | both   | 1.3.6+1.21.1                   |
| [jei](https://modrinth.com/project/jei)                                                                           | mod          | both   | 19.76.1.484                    |
| [kerria-opt](https://modrinth.com/project/kerria-opt)                                                             | mod          | client | 1.4.0+1.21.1-neoforge          |
| [kiwi](https://modrinth.com/project/kiwi)                                                                         | mod          | both   | 15.8.9+neoforge                |
| [konkrete](https://modrinth.com/project/konkrete)                                                                 | mod          | both   | 1.9.9-1.21-neoforge            |
| [kotlin-for-forge](https://modrinth.com/project/kotlin-for-forge)                                                 | mod          | both   | 5.14.0                         |
| [ksyxis](https://modrinth.com/project/ksyxis)                                                                     | mod          | server | 1.4.6                          |
| [lambdynamiclights](https://modrinth.com/project/lambdynamiclights)                                               | mod          | client | 4.8.12+1.21.1                  |
| [libipn](https://modrinth.com/project/libipn)                                                                     | mod          | client | neoforge-1.21.1-6.6.3          |
| [lighty](https://modrinth.com/project/lighty)                                                                     | mod          | client | 3.0.0-beta.8+1.21.1            |
| [lithium](https://modrinth.com/project/lithium)                                                                   | mod          | both   | mc1.21.1-0.15.4-neoforge       |
| [lithosphere](https://modrinth.com/project/lithosphere)                                                           | mod          | both   | 1.9+mod                        |
| [lithostitched](https://modrinth.com/project/lithostitched)                                                       | mod          | server | 1.8.1-neoforge-21.1            |
| [lootr](https://modrinth.com/project/lootr)                                                                       | mod          | both   | 1.21.1-1.11.38.128             |
| [macaws-fences-and-walls](https://modrinth.com/project/macaws-fences-and-walls)                                   | mod          | both   | 1.2.1                          |
| [macaws-windows](https://modrinth.com/project/macaws-windows)                                                     | mod          | both   | 2.4.2                          |
| [mcwifipnp](https://modrinth.com/project/mcwifipnp)                                                               | mod          | both   | 1.9.0                          |
| [mega](https://modrinth.com/project/mega)                                                                         | mod          | both   | 4.11.0                         |
| [melody](https://modrinth.com/project/melody)                                                                     | mod          | both   | 1.0.10-1.21-neoforge           |
| [merequester](https://modrinth.com/project/merequester)                                                           | mod          | both   | 1.21.1-1.5.1+neoforge          |
| [mezzconfig](https://modrinth.com/project/mezzconfig)                                                             | mod          | both   | 0.7.6                          |
| [modelfix](https://modrinth.com/project/modelfix)                                                                 | mod          | client | 1.21-1.10                      |
| [modernfix](https://modrinth.com/project/modernfix)                                                               | mod          | both   | 5.29.2+mc1.21.1                |
| [moonlight](https://modrinth.com/project/moonlight)                                                               | mod          | both   | 1.21.1-3.9.12                  |
| [natures-compass](https://modrinth.com/project/natures-compass)                                                   | mod          | both   | 1.21.1-3.4.0-neoforge          |
| [necronomicon](https://modrinth.com/project/necronomicon)                                                         | mod          | both   | 1.6.0+1.21                     |
| [netherportalfix](https://modrinth.com/project/netherportalfix)                                                   | mod          | server | 21.1.1+neoforge-1.21.1         |
| [new-glowing-ores](https://modrinth.com/project/new-glowing-ores)                                                 | resourcepack | client | 2.0-1.21-border                |
| [no-chat-reports](https://modrinth.com/project/no-chat-reports)                                                   | mod          | both   | NeoForge-1.21.1-v2.9.1         |
| [no-enderman-grief](https://modrinth.com/project/no-enderman-grief)                                               | mod          | both   | v3.1.0+mc1.20.2-1.21.8+mod     |
| [noisium](https://modrinth.com/project/noisium)                                                                   | mod          | server | 2.3.0+mc1.21-1.21.1            |
| [nomorephantoms](https://modrinth.com/project/nomorephantoms)                                                     | mod          | both   | 1.0.7+mod                      |
| [notenoughrecipebook](https://modrinth.com/project/notenoughrecipebook)                                           | mod          | both   | 0.6.2.1+1.21.1                 |
| [obe](https://modrinth.com/project/obe)                                                                           | mod          | client | 2.0.0-beta.8                   |
| [ok-zoomer](https://modrinth.com/project/ok-zoomer)                                                               | mod          | client | 10.0.0-beta.15                 |
| [owo-lib](https://modrinth.com/project/owo-lib)                                                                   | mod          | both   | 0.12.15.6-beta.1+1.21          |
| [packet-fixer](https://modrinth.com/project/packet-fixer)                                                         | mod          | both   | 3.3.1                          |
| [particle-core](https://modrinth.com/project/particle-core)                                                       | mod          | client | 0.3.3+1.21+neoforge            |
| [placebo](https://modrinth.com/project/placebo)                                                                   | mod          | both   | 1.21.1-9.9.4                   |
| [polymorph](https://modrinth.com/project/polymorph)                                                               | mod          | both   | 1.2.0+1.21.1                   |
| [power-grid](https://modrinth.com/project/power-grid)                                                             | mod          | both   | 0.6.2                          |
| [prickle](https://modrinth.com/project/prickle)                                                                   | mod          | both   | 21.1.11                        |
| [puzzles-lib](https://modrinth.com/project/puzzles-lib)                                                           | mod          | both   | 21.1.66                        |
| [ramadan-delight](https://modrinth.com/project/ramadan-delight)                                                   | mod          | both   | 1.7                            |
| [reeses-sodium-options](https://modrinth.com/project/reeses-sodium-options)                                       | mod          | client | mc1.21.1-2.2.9+neoforge        |
| [resourceful-config](https://modrinth.com/project/resourceful-config)                                             | mod          | both   | 3.0.11                         |
| [resourceful-lib](https://modrinth.com/project/resourceful-lib)                                                   | mod          | both   | 3.0.12                         |
| [rightclickharvest](https://modrinth.com/project/rightclickharvest)                                               | mod          | server | 4.7.2+1.21.1                   |
| [rpl](https://modrinth.com/project/rpl)                                                                           | mod          | both   | 2.1.2                          |
| [sable](https://modrinth.com/project/sable)                                                                       | mod          | both   | 2.0.7+mc1.21.1                 |
| [sablecat](https://modrinth.com/project/sablecat)                                                                 | mod          | both   | 1.0.4                          |
| [searchables](https://modrinth.com/project/searchables)                                                           | mod          | client | 1.0.2                          |
| [servercore](https://modrinth.com/project/servercore)                                                             | mod          | server | 1.5.19+1.21.1                  |
| [shatterbyte-lib](https://modrinth.com/project/shatterbyte-lib)                                                   | mod          | both   | 0.6.3.3+1.21                   |
| [showyouridentity](https://modrinth.com/project/showyouridentity)                                                 | mod          | both   | 1.21.1-1.1.0-neoforge          |
| [shulkerboxtooltip](https://modrinth.com/project/shulkerboxtooltip)                                               | mod          | both   | 5.1.9+1.21.1-neoforge          |
| [simplest-paxels](https://modrinth.com/project/simplest-paxels)                                                   | mod          | both   | 1.0.6                          |
| [slice-and-dice](https://modrinth.com/project/slice-and-dice)                                                     | mod          | both   | 4.3.4                          |
| [sodium-extra](https://modrinth.com/project/sodium-extra)                                                         | mod          | client | mc1.21.1-0.9.7+neoforge        |
| [sodium](https://modrinth.com/project/sodium)                                                                     | mod          | client | mc1.21.1-0.8.15-neoforge       |
| [sophisticated-backpacks-omega-crafting](https://modrinth.com/project/sophisticated-backpacks-omega-crafting)     | mod          | both   | 1.0.0                          |
| [sophisticated-backpacks](https://modrinth.com/project/sophisticated-backpacks)                                   | mod          | both   | 1.21.1-3.26.28.2310            |
| [sophisticated-core](https://modrinth.com/project/sophisticated-core)                                             | mod          | both   | 1.21.1-1.5.55.2561             |
| [spark](https://modrinth.com/project/spark)                                                                       | mod          | both   | 1.10.124-neoforge              |
| [still-life](https://modrinth.com/project/still-life)                                                             | mod          | both   | 0.1.1+mod                      |
| [structure-layout-optimizer](https://modrinth.com/project/structure-layout-optimizer)                             | mod          | server | 1.0.14+1.21.1-neoforge         |
| [strut-your-stuff](https://modrinth.com/project/strut-your-stuff)                                                 | mod          | both   | 1.3.1                          |
| [supplementaries](https://modrinth.com/project/supplementaries)                                                   | mod          | both   | 1.21.1-4.1.10                  |
| [tab-health-display](https://modrinth.com/project/tab-health-display)                                             | mod          | both   | 1.0.0                          |
| [tcdcommons](https://modrinth.com/project/tcdcommons)                                                             | mod          | both   | 3.12.8+neoforge-1.21.1-rev.1   |
| [veil](https://modrinth.com/project/veil)                                                                         | mod          | both   | 4.6.2                          |
| [vinurl](https://modrinth.com/project/vinurl)                                                                     | mod          | both   | 2.6.0+1.21.1-neoforge          |
| [what-are-they-up-to](https://modrinth.com/project/what-are-they-up-to)                                           | mod          | both   | 1.21.0-1.2.7                   |
| [worldedit](https://modrinth.com/project/worldedit)                                                               | mod          | both   | 7.3.8                          |
| [xaeros-map-server-utils](https://modrinth.com/project/xaeros-map-server-utils)                                   | mod          | both   | 1.1.0+mod                      |
| [xaeros-minimap](https://modrinth.com/project/xaeros-minimap)                                                     | mod          | both   | neoforge-1.21.1-26.6.0         |
| [xaeros-world-map](https://modrinth.com/project/xaeros-world-map)                                                 | mod          | both   | neoforge-1.21.1-1.47.0         |
| [yacl](https://modrinth.com/project/yacl)                                                                         | mod          | both   | 3.8.2+1.21.1-neoforge          |
| [yungs-api](https://modrinth.com/project/yungs-api)                                                               | mod          | both   | 1.21.1-NeoForge-5.1.9          |
| [yungs-better-end-island](https://modrinth.com/project/yungs-better-end-island)                                   | mod          | server | 1.21.1-NeoForge-3.1.2          |
| [yungs-better-nether-fortresses](https://modrinth.com/project/yungs-better-nether-fortresses)                     | mod          | server | 1.21.1-NeoForge-3.1.5          |
| [yungs-bridges](https://modrinth.com/project/yungs-bridges)                                                       | mod          | server | 1.21.1-NeoForge-5.1.1          |
| [zambielib](https://modrinth.com/project/zambielib)                                                               | mod          | both   | 1.3.0+1.21.1-neoforge          |
| [zfastnoise](https://modrinth.com/project/zfastnoise)                                                             | mod          | server | 1.0.13+1.21.1+neoforge         |

<!-- AZALEA_MODLIST_END -->

</details>

<details>
<summary><b>External content</b></summary>

| Name                                                               | Type         | Side   | Version |
| ------------------------------------------------------------------ | ------------ | ------ | ------- |
| [Vanilla Tweaks](https://vanillatweaks.net/picker/resource-packs/) | resourcepack | client | r472969 |

</details>
