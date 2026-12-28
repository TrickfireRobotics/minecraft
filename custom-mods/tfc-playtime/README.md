# tfc-playtime

A server-side NeoForge mod that counts how long people actually play, rather
than how long they are connected, and says so in the player list.

Vanilla's `minecraft:play_time` ticks up the whole time a client is attached,
so an afk farm running overnight outscores a week of real sessions. This keeps
its own counter that stops when someone goes idle, and writes the result to
`world/data/tfc_playtime.json` for the Discord bot and the dashboard to read.

## What counts as being there

Looking around. The mod watches each player's yaw and pitch every tick, and any
change at all resets the idle timer. Fifteen minutes without one and they are
AFK; the counter stops and resumes the moment they move the mouse.

Walking does not count on its own, and that is deliberate. On a Create pack a
player parked on a moving contraption, a train, a boat, or an elytra glide
changes position forever without a hand on the keyboard, which is the case this
is here to catch. Nobody plays for fifteen minutes without once moving the view.

Mining or crafting while staring dead ahead would be a false positive, so the
mod also wakes a player on the events that mean they did something: breaking or
placing a block, right-clicking a block, item, or entity, hitting something,
opening a container, chatting, and running any command.

## What it looks like

An AFK player's name goes grey in the player list with ` [AFK]` after it, and
nothing else changes.

That restraint is the point. Show Your Identity draws pronouns and pride flags
next to the vanilla name component in chat, above heads, and in the player list,
and it finds that component by position. This mod only answers NeoForge's
`PlayerEvent.TabListNameFormat`, and only for players who are actually AFK -
everyone else gets a null display name, which means vanilla's own. That event
feeds exactly one packet, `UPDATE_DISPLAY_NAME`, so chat and nameplates never
see it and Show Your Identity keeps working untouched.

## Commands

| Command             | Who      | What                                            |
| ------------------- | -------- | ----------------------------------------------- |
| `/playtime`         | anyone   | your own active playtime                        |
| `/playtime <name>`  | anyone   | someone else's, online or not                   |
| `/playtime top`     | anyone   | the ten most active players                     |
| `/afk`              | anyone   | go AFK now instead of waiting out the timer     |

There is no command to come back. Any activity clears AFK, and running a command
is activity, so a toggle would undo itself the moment it was typed.

## Where the numbers start

The first time a server starts with this mod and has no ledger yet, it imports
everyone's `minecraft:play_time` out of `world/stats/` so nobody's history
restarts at zero. Those starting totals are only as honest as the vanilla
numbers were - afk time is baked into them - but everything added afterwards is
active time.

Names come from the server's username cache, which is also what keeps fake
players out of the import: nothing that never authenticated with Mojang has an
entry in it. A stats file whose UUID is not in the cache is skipped and logged.

## The file

`world/data/tfc_playtime.json`, rewritten every 30 seconds and on every
disconnect and shutdown, always through a temp file and an atomic move so a
reader never catches it half-written. Players are sorted by active playtime, so
a leaderboard is the first N rows.

```json
{
  "version": 1,
  "updatedAt": 1767000000,
  "afkThresholdSeconds": 900,
  "players": [
    {
      "uuid": "...",
      "name": "elara",
      "activeSeconds": 54321,
      "lastSeen": 1767000000,
      "online": true,
      "afk": false
    }
  ]
}
```

`afkSince` is only present while a player is AFK. Living in the world directory
means it is covered by the same backups as everything else and travels with the
world rather than the install.

## Config

`config/tfc_playtime-common.toml`, shipped as a server override. Common rather
than server config so it sits with the rest of the pack's configs instead of
inside the world.

```toml
[afk]
	minutes = 15
	tabTag = true
	tabTagText = " [AFK]"

[export]
	intervalSeconds = 30
```

## Build

```sh
./gradlew build          # from this directory
../../build-mod.sh       # or from the repo root, also copies the jar into overrides
```

`build-mod.sh` drops `tfc-playtime.jar` into `overrides/server/mods/`, since
clients have no use for it, so commit the source and the jar together.
