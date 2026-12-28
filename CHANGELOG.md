# Changelog

## [Current]

## [1.6.4] - 2026-12-28

- backpacks hold more the further up the tiers you go, and every tier now fills whole rows instead of ending on a half-empty one. Diamond holds 120 in 10 rows of 12, netherite 144 in 12 rows of 12, and upgrade slots run 1, 2, 4, 8, 9, 10

## [1.6.3] - 2026-12-28

- the Omega Crafting upgrade loads again on the latest Sophisticated Backpacks and Core, instead of refusing to start because its version check still names the old 3.25 and 1.4 releases

## [1.6.2] - 2026-12-28

- added back sophisticated backpacks cause of bug

## [1.6.1] - 2026-12-28

- the Discord playtime board counts in hours instead of days, and both widgets line up in proper columns
- AE2's plain quartz and fluix tools no longer exist, so its tool line stops duplicating the vanilla one. The Fluix Upgrade template goes with them, since it only ever made those. Wrenches, cutting knives, the charged staff, entropy manipulator, matter cannon, colour applicator and network tool are all untouched

## [1.6.0] - 2026-12-28

- brought back Create Power Grid and added Create Electro Energetics
- added Create Wings Plus and Create Airspace, so you can build an airport with runway markings, lights, baggage carts and a windsock
- operators can use `/foliage` to plant Still Life trees, bushes and ground cover across a WorldEdit selection, following the slopes of hand-built terrain
- the server throttles Distant Horizons terrain streaming instead of pushing it at a fixed rate, so players on slower or higher-latency connections stop dropping out with "Timed out" shortly after joining
- the server now waits 60 seconds instead of 30 before giving up on a quiet connection, so a client that stalls while loading no longer gets dropped straight away
- seeing what someone has open in their inventory refreshes once every three seconds instead of twice a second, which cuts a large amount of upload traffic from every player in a GUI
- you keep your existing playtime, including past AFK hours. Going forward, 15 minutes of inactivity pauses the clock and greys out your name in the player list. Looking around starts the clock again, but walking alone doesn’t
- `/playtime`, `/playtime <name>` and `/playtime top` show active playtime, and `/afk` marks you away without waiting out the timer
- the server's Discord gets a playtime board and a live online-players list, kept in two messages that update themselves
- pronouns and pride flags show up next to names in chat again: No Chat Reports was turning every player message into a system message, which strips the sender and takes Show Your Identity and Chat Heads down with it
- added Better Tab Info, so the player list scrolls and fits in fewer columns now that it has health, pronouns and AFK tags in it
- switched from Simple Discord Rich Presence to DiscordPresence
- removed Better Block Entities and updated OBE to `2.0.0-beta.8`

## [1.5.0] - 2026-12-23

- replaced the six separate dark UI packs with one larger `trickfirecraft-ui` pack; existing installs need to enable it and disable the old dark packs manually
- `/panorama` saves a title screen panorama resource pack from where you stand, shaders and all
- emptying a grave puts your curios back in their own slots instead of loose in your pack
- added more Create content: train decorations, Farmer's Delight automation, repeating schematics, renewable resource recipes, and colored or vertical item vaults
- Aeronautics gets extra engines, redstone math, transmission and linkage parts, proper copycat weight, and lift fixes
- SableCat adds recovery tools and automatic backups for Aeronautics vehicles, and `/backup` can make fast asynchronous world backups
- expanded AE2 with larger storage and crafting cells, faster automation tools, and FE storage through Applied Flux
- added Advanced Peripherals and CC:C Bridge so ComputerCraft programs can work with more devices and Create machines
- EMI now shows loot tables, villager trades, and enchantment details; Jade shows more information for Create, ComputerCraft, Lootr, and Extended AE
- added BetterF3 with Spark profiling, health in the player list, WorldEdit for operators, and No Chat Reports
- Crash Assistant replaces Not Enough Crashes, and dedicated fixes cover oversized packets, Nether portal links, uncapped attributes, and furnace performance
- the game now tells you on launch when a newer version of the pack is out, and the server turns you away with an actual explanation if you join on an old one

## [1.4.0] - 2026-12-19

- oak saplings grow vanilla-shaped again, so Create tree farms stop getting eaten
- EMI now shows Create machine recipes (mixing, pressing, crushing, sequenced assembly, etc.)
- removed waystones for @CPrutean 's request
- added create propulsion
- fixed ui mods

## [1.3.0] - 2026-12-18

- updating the pack no longer wipes your settings
- added util
- added companion for easier pets
- added more integrations
- added back xaeros (why was it gone)

## [1.2.0] - 2026-12-18

- fixed REI x create
- added ae2
- added distant horizonts
- removed power grid

## [1.1.1] - 2026-12-17

- updated configs

## [1.1.0] - 2026-12-17

- changed worldgen
- polished & optimized

## [1.0.0] - 2026-12-17

- Initial 1.0.0 release

## [0.1.0] - 2026-12-17

- Initial modpack on Minecraft 1.21.1 with NeoForge 21.1.268
