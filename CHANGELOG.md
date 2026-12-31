# Changelog

## [Current]

## [1.7.2] - 2026-12-30

- asphalt comes in all sixteen colours now, as a block, a slab and stairs. Put any asphalt in a stonecutter and every colour is in the list, two slabs or one stair per block as usual, and any colour cuts back to plain the same way. No dye needed. They walk as fast as black asphalt, nothing spawns on them either, and they show up on a map in their own colour
- nothing spawns on asphalt any more, so a runway, an apron or a plaza stays empty at night without a single light on it. Lighting a whole airport is the one fix that was never available, since the lights sit in the surface the planes sit on. Only natural spawning is affected: spawners, spawn eggs, breeding and raids work on asphalt as they always did, and mobs can still walk onto it from the grass next to it
- middle clicking a block with a full hotbar no longer eats your wrench. Pick block has to put the item somewhere, and vanilla picks the first slot that is not enchanted, which means a wrench, a drill or a plain netherite pickaxe goes before a Protection I leather cap. It now takes whatever is not a tool first, then an unenchanted tool, and leaves enchanted tools and the wrench alone. In creative with a full inventory that item was being destroyed outright, not moved
- putting a copycat vertical step in the crafting grid gives a copycat step again. Create Connected ships its own vertical step, identical in name and texture to the Copycats+ one and in the same item tag, and its upgrade recipe reads as a vertical step into the same vertical step, so the grid could pick that over the conversion back to a step. That recipe is gone, and both vertical steps now convert to a step the same way

## [1.7.1] - 2026-12-30

- the title screen panorama comes with the pack itself now instead of being a resource pack you had to turn on, so it is there after an update without touching your settings. Turning on a panorama pack of your own still overrides it

## [1.7.0] - 2026-12-30

- seeds press into one plant oil again. Diesel Generators, Electro Energetics and Crafts & Additions each turned seeds into their own oil at the same rate, and a press takes whichever of those recipes loaded first, so a farm could start producing an oil that refuses to share a pipe or tank with the one already in the system. Diesel Generators plant oil is now the only one: the other two recipes are gone, their fluids no longer count as plant oil anywhere, and their buckets are out of creative and EMI. Everything that burns or mixes plant oil reads the shared tag, so generators, biodiesel, transformer oil, liquid blaze burners and biomass all work the same, and Create Propulsion thrusters now get an oil they recognise as fuel
- if you already have Electro Energetics plant oil or Crafts & Additions seed oil sitting in a tank, a mixer turns either one back into Diesel Generators plant oil at no loss, 500mB at a time. Pipe the stuck oil into a basin and pipe the good oil back out
- sorting and moving items in a backpack with a stack upgrade in it works again. The keys were leaving the backpack untouched, saying "no room", or scattering items into the wrong slots, because Inventory Profiles Next plans both on the assumption that nothing stacks past 64. A backpack holding more than that now sorts itself, and moving to or from it goes through the backpack as well. Backpacks without a stack upgrade behave the way they always did
- backpack screens no longer carry two sets of the same buttons. The backpack's own sort, sort order and the two transfer arrows are gone in favour of the Inventory Profiles ones that sit on the same screen, and the IPN sort button is back on by default. Sorting a stacked backpack follows your IPN sort order as closely as the backpack can manage, so there is nothing left to set per backpack
- armor hiding is now the pack's own mod and sits in Options → Skin Customization, with a live preview of your character beside the toggles. Five things, each simply on or off: helmet, chestplate, leggings, boots, elytra. Defaults to helmet and elytra shown, the rest hidden. Your choice is what everyone else sees too, and anyone who somehow does not have it is drawn by your own settings
- armor no longer flashes back every time you take a hit. The old mod's combat detection was ORed with a server-wide setting that defaulted to on, so the toggle in your own settings could never turn it off. That feature is simply gone
- hiding your chestplate hides all of it. Estrogen draws a second chest piece over its chest feature in the chestplate's own texture, colour and trim, and the old mod had no idea, so a hidden chestplate still showed up as a dyed chest and nothing else. The chest piece now goes with the chestplate and the plain feature comes back in its place, physics and all
- opacity, presets, per-item exclusions and per-player overrides are gone with the old mod. If you were using partial transparency rather than hiding outright, there is no equivalent

## [1.6.4] - 2026-12-28

- backpacks hold more the further up the tiers you go, and every tier now fills whole rows instead of ending on a half-empty one, whatever upgrades you have in. Diamond holds 132, netherite 144, and upgrade slots run 1, 2, 4, 8, 9, 10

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
