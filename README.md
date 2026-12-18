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

| Script                | What it does                                                               |
| --------------------- | -------------------------------------------------------------------------- |
| `./update-configs.sh` | Pulls `options.txt` and `config/` back out of a Prism instance             |
| `./release.sh`        | Bumps the version from the `[Current]` changelog section, tags, and pushes |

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

To push a changed default to people who already have the file, drop an empty `CONFIG_MANAGER_UPDATE_FLAG` into `overrides/client/config/` for that release. Config Manager overwrites the files the pack ships, leaves everything else alone, and deletes the flag. Remember to remove it again afterwards.

The catch is `options.txt`: it holds the enabled resource pack list alongside keybinds and video settings, so adding or removing a resource pack will not take effect for anyone who already has the file. Either say so in the changelog or ship the update flag for that release.

<!-- MODRINTH_REMOVE_END -->

## `Contents`

This is the list of content with links and versions. Most of it comes from `Modrinth`, but some from `Vanilla Tweaks` or other places.

<details>
<summary><b>Modrinth content</b></summary>

<!-- AZALEA_MODLIST_START -->

| Name                                                                                                                                          | Type         | Side   | Version                        |
| --------------------------------------------------------------------------------------------------------------------------------------------- | ------------ | ------ | ------------------------------ |
| [3dskinlayers](https://modrinth.com/project/3dskinlayers)                                                                                     | mod          | client | 1.12.0                         |
| [accelerated-decay](https://modrinth.com/project/accelerated-decay)                                                                           | mod          | both   | 21.1.1                         |
| [ae2](https://modrinth.com/project/ae2)                                                                                                       | mod          | both   | 19.2.20                        |
| [another-furniture](https://modrinth.com/project/another-furniture)                                                                           | mod          | both   | 4.0.3                          |
| [appleskin](https://modrinth.com/project/appleskin)                                                                                           | mod          | both   | 3.0.9+mc1.21                   |
| [applied-energistics-2-wireless-terminals](https://modrinth.com/project/applied-energistics-2-wireless-terminals)                             | mod          | both   | 19.6.1                         |
| [architectury-api](https://modrinth.com/project/architectury-api)                                                                             | mod          | both   | 13.0.12+neoforge               |
| [athena-ctm](https://modrinth.com/project/athena-ctm)                                                                                         | mod          | client | 4.0.6                          |
| [azimuth-api](https://modrinth.com/project/azimuth-api)                                                                                       | mod          | both   | 1.4.10                         |
| [badoptimizations](https://modrinth.com/project/badoptimizations)                                                                             | mod          | client | 3.0.1                          |
| [badpackets](https://modrinth.com/project/badpackets)                                                                                         | mod          | both   | neo-0.8.2                      |
| [balm](https://modrinth.com/project/balm)                                                                                                     | mod          | both   | 21.0.68+neoforge-1.21.1        |
| [beautify](https://modrinth.com/project/beautify)                                                                                             | mod          | both   | 2.0.2                          |
| [better-advancements](https://modrinth.com/project/better-advancements)                                                                       | mod          | client | 0.4.3.21                       |
| [better-block-entities](https://modrinth.com/project/better-block-entities)                                                                   | mod          | client | 1.3.4+mc1.21.1                 |
| [better-modlist](https://modrinth.com/project/better-modlist)                                                                                 | mod          | client | 21.1.5                         |
| [better-stats](https://modrinth.com/project/better-stats)                                                                                     | mod          | both   | 3.13.9+neoforge-1.21.1-rev.1   |
| [c2me-neoforge](https://modrinth.com/project/c2me-neoforge)                                                                                   | mod          | both   | 0.4.0-alpha.0.124+1.21.1       |
| [cc-tweaked](https://modrinth.com/project/cc-tweaked)                                                                                         | mod          | both   | 1.122.0                        |
| [cerulean-advancements](https://modrinth.com/project/cerulean-advancements)                                                                   | mod          | server | 2.0.0+1.21.1-neoforge          |
| [chat-heads](https://modrinth.com/project/chat-heads)                                                                                         | mod          | client | 0.15.7                         |
| [chatanimation](https://modrinth.com/project/chatanimation)                                                                                   | mod          | client | 1.3.6+neoforge-1.21            |
| [cherished-worlds](https://modrinth.com/project/cherished-worlds)                                                                             | mod          | client | 10.1.1+1.21.1                  |
| [chipped](https://modrinth.com/project/chipped)                                                                                               | mod          | both   | 4.0.2                          |
| [chunky](https://modrinth.com/project/chunky)                                                                                                 | mod          | both   | 1.4.23                         |
| [cloth-config](https://modrinth.com/project/cloth-config)                                                                                     | mod          | both   | 15.0.166+neoforge              |
| [comforts](https://modrinth.com/project/comforts)                                                                                             | mod          | both   | 9.0.5+1.21.1                   |
| [companion](https://modrinth.com/project/companion)                                                                                           | mod          | server | 6.3.1+neoforge                 |
| [complementary-reimagined](https://modrinth.com/project/complementary-reimagined)                                                             | shader       | client | r5.10.1                        |
| [configmanager](https://modrinth.com/project/configmanager)                                                                                   | mod          | both   | 1.0.1                          |
| [connector](https://modrinth.com/project/connector)                                                                                           | mod          | both   | 2.0.0-beta.17+1.21.1           |
| [constant-music](https://modrinth.com/project/constant-music)                                                                                 | mod          | client | 1.1.5-neoforge+1.21.1          |
| [continents](https://modrinth.com/project/continents)                                                                                         | mod          | both   | 1.1.14                         |
| [continuity](https://modrinth.com/project/continuity)                                                                                         | mod          | client | 3.0.0+1.21.neoforge            |
| [controlling](https://modrinth.com/project/controlling)                                                                                       | mod          | client | 19.0.7                         |
| [copycats](https://modrinth.com/project/copycats)                                                                                             | mod          | both   | 3.0.11+mc.1.21.1-neoforge      |
| [coroutil](https://modrinth.com/project/coroutil)                                                                                             | mod          | both   | 1.21.0-1.3.8                   |
| [create-aeronautics](https://modrinth.com/project/create-aeronautics)                                                                         | mod          | both   | 1.3.3+mc1.21.1                 |
| [create-ballast](https://modrinth.com/project/create-ballast)                                                                                 | mod          | both   | 0.1.1                          |
| [create-big-cannons](https://modrinth.com/project/create-big-cannons)                                                                         | mod          | both   | 5.11.7                         |
| [create-bits-n-bobs](https://modrinth.com/project/create-bits-n-bobs)                                                                         | mod          | both   | 2.3.5                          |
| [create-cafe](https://modrinth.com/project/create-cafe)                                                                                       | mod          | server | 1.4.3                          |
| [create-connected](https://modrinth.com/project/create-connected)                                                                             | mod          | both   | 1.3.4-mc1.21.1                 |
| [create-darkmode](https://modrinth.com/project/create-darkmode)                                                                               | resourcepack | client | 1                              |
| [create-deco](https://modrinth.com/project/create-deco)                                                                                       | mod          | both   | 2.1.3                          |
| [create-design-n-decor](https://modrinth.com/project/create-design-n-decor)                                                                   | mod          | both   | 2.2b                           |
| [create-diesel-generators](https://modrinth.com/project/create-diesel-generators)                                                             | mod          | both   | 1.21.1-1.3.16                  |
| [create-dragons-plus](https://modrinth.com/project/create-dragons-plus)                                                                       | mod          | both   | 1.11.9                         |
| [create-encased](https://modrinth.com/project/create-encased)                                                                                 | mod          | both   | 1.21.1-1.10.1-fix1             |
| [create-enchantment-industry](https://modrinth.com/project/create-enchantment-industry)                                                       | mod          | both   | 2.5.4b                         |
| [create-estrogen](https://modrinth.com/project/create-estrogen)                                                                               | mod          | both   | 2.0.0+1.21.1-neoforge          |
| [create-fast-schematic-cannon](https://modrinth.com/project/create-fast-schematic-cannon)                                                     | mod          | both   | 1.21.1-2.6.3-neoforge          |
| [create-framed](https://modrinth.com/project/create-framed)                                                                                   | mod          | both   | 1.8.2+1.21.1                   |
| [create-goggles](https://modrinth.com/project/create-goggles)                                                                                 | mod          | both   | 6.1.1                          |
| [create-power-loader](https://modrinth.com/project/create-power-loader)                                                                       | mod          | both   | 2.0.5-mc1.21.1                 |
| [create-radars](https://modrinth.com/project/create-radars)                                                                                   | mod          | both   | 5.1.3-1.21.1                   |
| [create-railways-navigator](https://modrinth.com/project/create-railways-navigator)                                                           | mod          | both   | 0.10.1-beta+1.21.1-neoforge    |
| [create-smart-bounds](https://modrinth.com/project/create-smart-bounds)                                                                       | mod          | client | 1.1.0                          |
| [create-sophisticated-backpacks-compat](https://modrinth.com/project/create-sophisticated-backpacks-compat)                                   | mod          | both   | 1.0                            |
| [create-steam-n-rails-1.21.1](https://modrinth.com/project/create-steam-n-rails-1.21.1)                                                       | mod          | both   | 0.3.0-beta.2+neoforge-mc1.21.1 |
| [create-stock-bridge](https://modrinth.com/project/create-stock-bridge)                                                                       | mod          | both   | 1.21.1-0.2.0                   |
| [create-threaded-trains](https://modrinth.com/project/create-threaded-trains)                                                                 | mod          | server | 1.21.1-1.0.0                   |
| [create-totem-factory](https://modrinth.com/project/create-totem-factory)                                                                     | mod          | both   | 1.1.2+mc1.21.1-NeoForge        |
| [create-train-parts](https://modrinth.com/project/create-train-parts)                                                                         | mod          | both   | 0.7.0                          |
| [create-trimmed](https://modrinth.com/project/create-trimmed)                                                                                 | mod          | both   | 1.0.1                          |
| [create-waystones-recipes](https://modrinth.com/project/create-waystones-recipes)                                                             | mod          | both   | 3.0.1.b                        |
| [create](https://modrinth.com/project/create)                                                                                                 | mod          | both   | 6.0.10+mc1.21.1                |
| [createaddition](https://modrinth.com/project/createaddition)                                                                                 | mod          | both   | neoforge-1.21.1-1.7.2          |
| [curios](https://modrinth.com/project/curios)                                                                                                 | mod          | both   | 9.6.1+1.21.1                   |
| [cut-through](https://modrinth.com/project/cut-through)                                                                                       | mod          | client | v21.1.0-1.21.1-NeoForge        |
| [cynosure](https://modrinth.com/project/cynosure)                                                                                             | mod          | both   | 1.0.7-neoforge                 |
| [default-dark-mode](https://modrinth.com/project/default-dark-mode)                                                                           | resourcepack | client | 2026.12.0-1.21.2               |
| [distanthorizons](https://modrinth.com/project/distanthorizons)                                                                               | mod          | both   | 3.4.1-1.21.1                   |
| [distraction-free-recipes](https://modrinth.com/project/distraction-free-recipes)                                                             | mod          | client | 2.0.0+1.21.1-neoforge          |
| [dragonlib](https://modrinth.com/project/dragonlib)                                                                                           | mod          | both   | 3.1.0-beta.3+1.21.1-neoforge   |
| [dynamic-fps](https://modrinth.com/project/dynamic-fps)                                                                                       | mod          | client | 3.11.4                         |
| [emi-create-schematics](https://modrinth.com/project/emi-create-schematics)                                                                   | mod          | client | 1.1.1                          |
| [emi-loot](https://modrinth.com/project/emi-loot)                                                                                             | mod          | both   | 0.7.10+1.21+neoforge           |
| [emi-trades-reborn](https://modrinth.com/project/emi-trades-reborn)                                                                           | mod          | client | 2.0.0+neoforge                 |
| [emi](https://modrinth.com/project/emi)                                                                                                       | mod          | both   | 1.1.24+1.21.1+neoforge         |
| [emilink](https://modrinth.com/project/emilink)                                                                                               | mod          | both   | 1.1.13                         |
| [entityculling](https://modrinth.com/project/entityculling)                                                                                   | mod          | client | 1.12.3                         |
| [escalated](https://modrinth.com/project/escalated)                                                                                           | mod          | both   | 1.3.2                          |
| [estrogen](https://modrinth.com/project/estrogen)                                                                                             | mod          | both   | 6.0.13+1.21.1-neoforge         |
| [eunomia](https://modrinth.com/project/eunomia)                                                                                               | mod          | both   | neo-mc-1.21.0-1-0.3.19         |
| [euphoria-patches](https://modrinth.com/project/euphoria-patches)                                                                             | mod          | client | 1.11.7-r5.10.1-neoforge        |
| [extra-mod-integrations](https://modrinth.com/project/extra-mod-integrations)                                                                 | mod          | client | 1.0.3+1.21.1.neoforge          |
| [fancy-crops](https://modrinth.com/project/fancy-crops)                                                                                       | resourcepack | client | 1.3                            |
| [fancy-entity-renderer](https://modrinth.com/project/fancy-entity-renderer)                                                                   | mod          | client | 0.4.9                          |
| [fancymenu](https://modrinth.com/project/fancymenu)                                                                                           | mod          | both   | 3.11.2-1.21.1-neoforge         |
| [farmers-delight](https://modrinth.com/project/farmers-delight)                                                                               | mod          | both   | 1.21.1-1.3.4                   |
| [fast-better-grass](https://modrinth.com/project/fast-better-grass)                                                                           | resourcepack | client | 26.2                           |
| [ferrite-core](https://modrinth.com/project/ferrite-core)                                                                                     | mod          | both   | 7.0.3-neoforge                 |
| [flerovium](https://modrinth.com/project/flerovium)                                                                                           | mod          | client | 1.2.1                          |
| [forgified-fabric-api](https://modrinth.com/project/forgified-fabric-api)                                                                     | mod          | both   | 0.116.15+2.3.6+1.21.1          |
| [freecam](https://modrinth.com/project/freecam)                                                                                               | mod          | client | 1.3.0+mc1.21.1                 |
| [fzzy-config](https://modrinth.com/project/fzzy-config)                                                                                       | mod          | both   | 0.7.7+fix1+1.21+neoforge       |
| [gravestone-mod](https://modrinth.com/project/gravestone-mod)                                                                                 | mod          | both   | neoforge-1.21.1-1.0.40         |
| [guideme](https://modrinth.com/project/guideme)                                                                                               | mod          | both   | 21.1.22                        |
| [guys-armor-hud](https://modrinth.com/project/guys-armor-hud)                                                                                 | mod          | client | 1.1.1+mc1.21.1-neoforge        |
| [handcrafted](https://modrinth.com/project/handcrafted)                                                                                       | mod          | both   | 4.0.3                          |
| [hypertube](https://modrinth.com/project/hypertube)                                                                                           | mod          | both   | 0.6.1                          |
| [immediatelyfast](https://modrinth.com/project/immediatelyfast)                                                                               | mod          | client | 1.6.15+1.21.1-neoforge         |
| [interiors](https://modrinth.com/project/interiors)                                                                                           | mod          | both   | 0.6.1                          |
| [inventory-profiles-next](https://modrinth.com/project/inventory-profiles-next)                                                               | mod          | client | neoforge-1.21.1-2.2.5          |
| [iris](https://modrinth.com/project/iris)                                                                                                     | mod          | client | 1.8.14-beta.1+1.21.1-neoforge  |
| [ixeris](https://modrinth.com/project/ixeris)                                                                                                 | mod          | client | 4.7.1+1.21.1-neoforge          |
| [jade](https://modrinth.com/project/jade)                                                                                                     | mod          | both   | 15.11.0+neoforge               |
| [jamlib](https://modrinth.com/project/jamlib)                                                                                                 | mod          | both   | 1.3.6+1.21.1                   |
| [kerria-opt](https://modrinth.com/project/kerria-opt)                                                                                         | mod          | client | 1.4.0+1.21.1-neoforge          |
| [kiwi](https://modrinth.com/project/kiwi)                                                                                                     | mod          | both   | 15.8.9+neoforge                |
| [konkrete](https://modrinth.com/project/konkrete)                                                                                             | mod          | both   | 1.9.9-1.21-neoforge            |
| [kotlin-for-forge](https://modrinth.com/project/kotlin-for-forge)                                                                             | mod          | both   | 5.13.0                         |
| [ksyxis](https://modrinth.com/project/ksyxis)                                                                                                 | mod          | server | 1.4.6                          |
| [lambdynamiclights](https://modrinth.com/project/lambdynamiclights)                                                                           | mod          | client | 4.8.12+1.21.1                  |
| [libipn](https://modrinth.com/project/libipn)                                                                                                 | mod          | client | neoforge-1.21.1-6.6.3          |
| [lighty](https://modrinth.com/project/lighty)                                                                                                 | mod          | client | 3.0.0-beta.8+1.21.1            |
| [lithium](https://modrinth.com/project/lithium)                                                                                               | mod          | both   | mc1.21.1-0.15.4-neoforge       |
| [lithosphere](https://modrinth.com/project/lithosphere)                                                                                       | mod          | both   | 1.9+mod                        |
| [lithostitched](https://modrinth.com/project/lithostitched)                                                                                   | mod          | server | 1.8.1-neoforge-21.1            |
| [lootr](https://modrinth.com/project/lootr)                                                                                                   | mod          | both   | 1.21.1-1.11.38.127             |
| [macaws-fences-and-walls](https://modrinth.com/project/macaws-fences-and-walls)                                                               | mod          | both   | 1.2.1                          |
| [macaws-windows](https://modrinth.com/project/macaws-windows)                                                                                 | mod          | both   | 2.4.2                          |
| [mcwifipnp](https://modrinth.com/project/mcwifipnp)                                                                                           | mod          | both   | 1.9.0                          |
| [melody](https://modrinth.com/project/melody)                                                                                                 | mod          | both   | 1.0.10-1.21-neoforge           |
| [modelfix](https://modrinth.com/project/modelfix)                                                                                             | mod          | client | 1.21-1.10                      |
| [modernfix](https://modrinth.com/project/modernfix)                                                                                           | mod          | both   | 5.28.0+mc1.21.1                |
| [moonlight](https://modrinth.com/project/moonlight)                                                                                           | mod          | both   | 1.21.1-3.9.6                   |
| [natures-compass](https://modrinth.com/project/natures-compass)                                                                               | mod          | both   | 1.21.1-3.4.0-neoforge          |
| [new-glowing-ores](https://modrinth.com/project/new-glowing-ores)                                                                             | resourcepack | client | 2.0-1.21-border                |
| [no-enderman-grief](https://modrinth.com/project/no-enderman-grief)                                                                           | mod          | both   | v3.1.0+mc1.20.2-1.21.8+mod     |
| [noisium](https://modrinth.com/project/noisium)                                                                                               | mod          | server | 2.3.0+mc1.21-1.21.1            |
| [nomorephantoms](https://modrinth.com/project/nomorephantoms)                                                                                 | mod          | both   | 1.0.7+mod                      |
| [notenoughcrashes](https://modrinth.com/project/notenoughcrashes)                                                                             | mod          | both   | 4.4.9+1.21.1-neoforge          |
| [notenoughrecipebook](https://modrinth.com/project/notenoughrecipebook)                                                                       | mod          | both   | 0.6.2.1+1.21.1                 |
| [obe](https://modrinth.com/project/obe)                                                                                                       | mod          | client | 1.2.16-patch.1                 |
| [ok-zoomer](https://modrinth.com/project/ok-zoomer)                                                                                           | mod          | client | 10.0.0-beta.15                 |
| [particle-core](https://modrinth.com/project/particle-core)                                                                                   | mod          | client | 0.3.3+1.21+neoforge            |
| [polymorph](https://modrinth.com/project/polymorph)                                                                                           | mod          | both   | 1.2.0+1.21.1                   |
| [puzzles-lib](https://modrinth.com/project/puzzles-lib)                                                                                       | mod          | both   | 21.1.66                        |
| [ramadan-delight](https://modrinth.com/project/ramadan-delight)                                                                               | mod          | both   | 1.7                            |
| [reeses-sodium-options](https://modrinth.com/project/reeses-sodium-options)                                                                   | mod          | client | mc1.21.1-2.2.9+neoforge        |
| [resourceful-config](https://modrinth.com/project/resourceful-config)                                                                         | mod          | both   | 3.0.11                         |
| [resourceful-lib](https://modrinth.com/project/resourceful-lib)                                                                               | mod          | both   | 3.0.12                         |
| [rightclickharvest](https://modrinth.com/project/rightclickharvest)                                                                           | mod          | server | 4.7.2+1.21.1                   |
| [rpl](https://modrinth.com/project/rpl)                                                                                                       | mod          | both   | 2.1.2                          |
| [sable](https://modrinth.com/project/sable)                                                                                                   | mod          | both   | 2.0.6+mc1.21.1                 |
| [searchables](https://modrinth.com/project/searchables)                                                                                       | mod          | client | 1.0.2                          |
| [servercore](https://modrinth.com/project/servercore)                                                                                         | mod          | server | 1.5.19+1.21.1                  |
| [shatterbyte-lib](https://modrinth.com/project/shatterbyte-lib)                                                                               | mod          | both   | 0.6.3.3+1.21                   |
| [showyouridentity](https://modrinth.com/project/showyouridentity)                                                                             | mod          | both   | 1.21.1-1.1.0-neoforge          |
| [shulkerboxtooltip](https://modrinth.com/project/shulkerboxtooltip)                                                                           | mod          | both   | 5.1.9+1.21.1-neoforge          |
| [slice-and-dice](https://modrinth.com/project/slice-and-dice)                                                                                 | mod          | both   | 4.3.4                          |
| [sodium-extra](https://modrinth.com/project/sodium-extra)                                                                                     | mod          | client | mc1.21.1-0.9.7+neoforge        |
| [sodium](https://modrinth.com/project/sodium)                                                                                                 | mod          | client | mc1.21.1-0.8.15-neoforge       |
| [sophisticated-backpacks-digital-storage](https://modrinth.com/project/sophisticated-backpacks-digital-storage)                               | mod          | both   | 0.10.0+1.21.1                  |
| [sophisticated-backpacks](https://modrinth.com/project/sophisticated-backpacks)                                                               | mod          | both   | 1.21.1-3.26.27.2292            |
| [sophisticated-core](https://modrinth.com/project/sophisticated-core)                                                                         | mod          | both   | 1.21.1-1.5.51.2541             |
| [srdp](https://modrinth.com/project/srdp)                                                                                                     | mod          | client | 88.0.1                         |
| [still-life](https://modrinth.com/project/still-life)                                                                                         | mod          | both   | 0.1.1+mod                      |
| [structure-layout-optimizer](https://modrinth.com/project/structure-layout-optimizer)                                                         | mod          | server | 1.0.13+1.21.1-neoforge         |
| [strut-your-stuff](https://modrinth.com/project/strut-your-stuff)                                                                             | mod          | both   | 1.3.1                          |
| [supplementaries](https://modrinth.com/project/supplementaries)                                                                               | mod          | both   | 1.21.1-4.1.7                   |
| [tcdcommons](https://modrinth.com/project/tcdcommons)                                                                                         | mod          | both   | 3.12.8+neoforge-1.21.1-rev.1   |
| [the-pond-panorama](https://modrinth.com/project/the-pond-panorama)                                                                           | resourcepack | client | 1.0                            |
| [veil](https://modrinth.com/project/veil)                                                                                                     | mod          | both   | 4.6.0                          |
| [waystones](https://modrinth.com/project/waystones)                                                                                           | mod          | both   | 21.1.48+neoforge-1.21.1        |
| [what-are-they-up-to](https://modrinth.com/project/what-are-they-up-to)                                                                       | mod          | both   | 1.21.0-1.2.7                   |
| [xaeros-map-server-utils](https://modrinth.com/project/xaeros-map-server-utils)                                                               | mod          | both   | 1.1.0+mod                      |
| [xaeros-minimap-world-map-waystones-compatibility-forge](https://modrinth.com/project/xaeros-minimap-world-map-waystones-compatibility-forge) | mod          | both   | 2.1.0                          |
| [xaeros-minimap](https://modrinth.com/project/xaeros-minimap)                                                                                 | mod          | both   | neoforge-1.21.1-26.6.0         |
| [xaeros-world-map](https://modrinth.com/project/xaeros-world-map)                                                                             | mod          | both   | neoforge-1.21.1-1.47.0         |
| [yacl](https://modrinth.com/project/yacl)                                                                                                     | mod          | both   | 3.8.2+1.21.1-neoforge          |
| [yungs-api](https://modrinth.com/project/yungs-api)                                                                                           | mod          | both   | 1.21.1-NeoForge-5.1.9          |
| [yungs-better-end-island](https://modrinth.com/project/yungs-better-end-island)                                                               | mod          | server | 1.21.1-NeoForge-3.1.2          |
| [yungs-better-nether-fortresses](https://modrinth.com/project/yungs-better-nether-fortresses)                                                 | mod          | server | 1.21.1-NeoForge-3.1.5          |
| [yungs-bridges](https://modrinth.com/project/yungs-bridges)                                                                                   | mod          | server | 1.21.1-NeoForge-5.1.1          |
| [zannaghs-armor-hider](https://modrinth.com/project/zannaghs-armor-hider)                                                                     | mod          | both   | neo-mc-1.21.0-1-0.17.0         |
| [zfastnoise](https://modrinth.com/project/zfastnoise)                                                                                         | mod          | server | 1.0.13+1.21.1+neoforge         |

<!-- AZALEA_MODLIST_END -->

</details>

<details>
<summary><b>External content</b></summary>

| Name                                                               | Type         | Side   | Version |
| ------------------------------------------------------------------ | ------------ | ------ | ------- |
| [Vanilla Tweaks](https://vanillatweaks.net/picker/resource-packs/) | resourcepack | client | r472969 |

</details>
