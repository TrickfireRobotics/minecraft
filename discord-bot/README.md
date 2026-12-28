# discord-bot

Keeps two messages in one Discord channel up to date: a playtime leaderboard
and who is online right now. It edits the same two messages forever rather than
posting, so the channel stays a dashboard instead of a feed.

This is not the club's [discord-bot](https://github.com/TrickfireRobotics/discord-bot)
repo, which serves a different server. This one is only for the Minecraft
server, with its own application and token. The Python package and the command
are both called `mcbot`, because `discord-bot` is too generic a name to put on
anyone's `PATH`.

## What it reads

`world/data/tfc_playtime.json`, written by the
[tfc-playtime](../custom-mods/tfc-playtime) mod on the server. That is the only
thing it talks to - no RCON, no Mojang API, no dashboard. If the file is missing
or unreadable, both widgets say so. If it has not been rewritten in a few
minutes the server is down, so the playtime board stays up and the online list
is replaced with a note saying when it last reported in.

Running it anywhere other than the Minecraft host means that path has to be a
share or a mount, which is why it is configurable.

## Setup

Three things have to be done by hand in Discord, because no script can do them
for you. Everything after that is `./setup-bot.sh` from the repo root.

### 1. Make the Discord application

1. [Discord Developer Portal](https://discord.com/developers/applications) → **New Application**, name it whatever the server calls it
2. **Bot** in the sidebar → **Reset Token** → copy it. This is the only time it is shown
3. Leave every **Privileged Gateway Intent** off. The bot never reads a message or a member list, and asking for intents it does not need is the quickest way to fail verification later
4. Turn **Public Bot** off, unless you want other people adding it to their servers

### 2. Invite it to the server

The bot needs four permissions, and all four matter:

| Permission           | Why                                                  |
| -------------------- | ---------------------------------------------------- |
| View Channel         | see the channel at all                               |
| Send Messages        | post the two widgets the first time                  |
| Embed Links          | the widgets are embeds; without this they post empty |
| Read Message History | fetch the existing widgets in order to edit them     |

That last one is easy to miss. Without it every refresh fails to find the
messages it already posted and posts new ones instead, so the channel fills up.

Swap your application id into this URL and open it:

```
https://discord.com/api/oauth2/authorize?client_id=YOUR_APPLICATION_ID&scope=bot&permissions=84992
```

`84992` is exactly those four permissions. The bot needs no slash commands, so
`scope=bot` alone is enough.

### 3. Get the channel id

Enable **Settings → Advanced → Developer Mode** in Discord, then right-click the
channel → **Copy Channel ID**. Make the channel read-only for everyone else
first, or people will reply underneath the widgets and push them out of view.

### 4. Run the setup script

The server has no checkout of this repo - `azalea server` builds a game
directory, not a clone - so there is nothing to copy over. Grab the one script
and let it fetch the bot itself. **As the user the Minecraft server runs as**,
not as root:

```sh
curl -fsSLO https://raw.githubusercontent.com/TrickfireRobotics/minecraft/main/setup-bot.sh
bash setup-bot.sh
```

Download it rather than piping `curl` into `bash`: the script asks questions,
and a pipe takes over the stdin it needs to read the answers from.

With no `discord-bot/` sitting next to it, the script installs the bot straight
from GitHub with
`pipx install "git+https://github.com/TrickfireRobotics/minecraft.git#subdirectory=discord-bot"`.
From a checkout it installs that instead, editable, which is what you want on a
dev machine.

Either way it then asks for the world path, the channel id and the token, writes
the config, proves it can read the server's export before involving Discord at
all, and installs and starts the systemd service. It looks for
`azalea-server.json` to work out the world path on its own, so the default is
usually right. The token is never echoed and lands in a root-owned file with
mode 600.

It is safe to re-run. Pointed at an existing install it offers to keep the
config and only update the channel and world path, so it doubles as the way to
move the widgets to another channel.

Once it is up, `services` on the server lists it next to the Minecraft
server and the runners.

```
./setup-bot.sh --no-service          # config only, run mcbot yourself
./setup-bot.sh --config-dir DIR      # default /etc/trickfire-mcbot
./setup-bot.sh --service NAME        # default trickfire-mcbot
./setup-bot.sh --ref REF             # branch or tag to install, default main
```

The script refuses to run as root on purpose: pipx installs into the invoking
user's home, so running it with sudo would put the bot somewhere the service
user cannot reach. It calls sudo itself for the few steps that need it.

### Updating it later

Pushing to `main` deploys it. The `Deploy bot` workflow picks up any change
under `discord-bot/`, installs the exact commit that was pushed on the server's
own Actions runner, restarts the service, and fails the run if the bot does not
come back. There is nothing to do by hand.

It installs the pushed commit rather than `main` on purpose: two pushes in quick
succession would otherwise race, and the second runner to start could install
the first one's code.

The modpack release is a separate thing, so `azalea server update` never touches
the bot and a bot deploy never touches the modpack.

To force it, re-run the workflow from the Actions tab, or on the box:

```sh
pipx install --force "git+https://github.com/TrickfireRobotics/minecraft.git#subdirectory=discord-bot"
sudo systemctl restart trickfire-mcbot
```

`setup-bot.sh` again works too, and keeps the existing config.

### Doing it by hand instead

If you would rather not run the script, or it fell over partway:

```sh
pipx install "git+https://github.com/TrickfireRobotics/minecraft.git#subdirectory=discord-bot"
sudo mkdir -p /etc/trickfire-mcbot
sudo chown "$USER": /etc/trickfire-mcbot
mcbot init --config /etc/trickfire-mcbot/mcbot.toml \
	--ledger /home/trickfire/minecraft/world/data/tfc_playtime.json
```

Put the channel id in `discord.channel`, then check the Minecraft side before
touching Discord:

```sh
mcbot check --config /etc/trickfire-mcbot/mcbot.toml
```

If the playtime list looks right here, anything that goes wrong next is a
Discord problem, not a Minecraft one. Then the token and the unit:

```sh
sudo install -m 600 -o root -g root /dev/null /etc/trickfire-mcbot/env
echo 'MCBOT_DISCORD_TOKEN=...' | sudo tee /etc/trickfire-mcbot/env > /dev/null
```

`/etc/systemd/system/trickfire-mcbot.service`:

```ini
[Unit]
Description=TrickFire Minecraft Discord widgets
After=network-online.target
Wants=network-online.target

[Service]
Type=simple
User=trickfire
WorkingDirectory=/etc/trickfire-mcbot
EnvironmentFile=/etc/trickfire-mcbot/env
ExecStart=/home/trickfire/.local/bin/mcbot run --config /etc/trickfire-mcbot/mcbot.toml
Restart=on-failure
RestartSec=10

[Install]
WantedBy=multi-user.target
```

```sh
sudo systemctl daemon-reload
sudo systemctl enable --now trickfire-mcbot
journalctl -u trickfire-mcbot -f
```

The service does not need the Minecraft service to be running: with the server
down it keeps the playtime board up and says the server is offline, which is
more useful than the widgets disappearing.

## Config

`mcbot.toml`, in the working directory or wherever `-c` points.

```toml
ledger = "/home/trickfire/minecraft/world/data/tfc_playtime.json"

[discord]
channel = 0
state = "/etc/trickfire-mcbot/mcbot-state.json"

[widgets]
interval = 60
top = 15
stale_after = 3
```

| Key                  | What                                                               |
| -------------------- | ------------------------------------------------------------------ |
| `ledger`             | the mod's export                                                    |
| `discord.channel`    | the channel both widgets live in                                    |
| `discord.state`      | where the two message ids are remembered                            |
| `widgets.interval`   | seconds between rewrites, floor of 15                               |
| `widgets.top`        | how many players the playtime board lists                           |
| `widgets.stale_after`| minutes without a fresh export before the server is called offline  |

The token is only ever read from `MCBOT_DISCORD_TOKEN`, never from the file.

`state` is why a restart edits the messages that are already there instead of
posting new ones. Delete it and the next run posts a fresh pair and leaves the
old ones behind, which is also how to move the widgets to another channel:
change `channel`, delete the state, delete the old messages by hand.

## Commands

| Command        | What                                                |
| -------------- | --------------------------------------------------- |
| `mcbot init`   | write a starter config                               |
| `mcbot check`  | print both widgets as text, no Discord and no token  |
| `mcbot run`    | connect and keep the widgets up to date              |

## When something is wrong

| Symptom                              | Cause                                                      |
| ------------------------------------ | ---------------------------------------------------------- |
| New messages every minute            | missing Read Message History, so it cannot find its own     |
| Widgets are empty boxes              | missing Embed Links                                         |
| "Server unreachable"                 | `ledger` path is wrong, or the mod has not written yet       |
| "Server offline" but the server is up| the mod stopped writing; check the Minecraft log             |
| Nothing at all, no errors            | wrong `discord.channel`, or the bot is not in that channel   |

`mcbot check` answers the bottom three without touching Discord. To change the
channel or the world path after the fact, re-run `./setup-bot.sh` and say no
when it offers to replace the config.
