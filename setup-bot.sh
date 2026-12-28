#!/usr/bin/env bash
#
# Installs discord-bot/ as a systemd service and asks for everything it needs.
# Safe to re-run: it offers to keep or replace whatever is already there.

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BOT_DIR="$ROOT/discord-bot"

CONFIG_DIR="${MCBOT_CONFIG_DIR:-/etc/trickfire-mcbot}"
SERVICE="${MCBOT_SERVICE:-trickfire-mcbot}"
REPO="${MCBOT_REPO:-https://github.com/TrickfireRobotics/minecraft.git}"
REF="${MCBOT_REF:-main}"
WITH_SERVICE=1

BOLD=$'\033[1m'
DIM=$'\033[2m'
GREEN=$'\033[32m'
YELLOW=$'\033[33m'
RED=$'\033[31m'
RESET=$'\033[0m'

say() { printf '\n%s%s%s\n' "$BOLD" "$1" "$RESET"; }
note() { printf '%s  %s%s\n' "$DIM" "$1" "$RESET"; }
ok() { printf '%s✓%s %s\n' "$GREEN" "$RESET" "$1"; }
warn() { printf '%s!%s %s\n' "$YELLOW" "$RESET" "$1" >&2; }
die() {
	printf '%s✗%s %s\n' "$RED" "$RESET" "$1" >&2
	exit 1
}

usage() {
	cat <<EOF
Usage: ./setup-bot.sh [options]

Installs the Minecraft Discord widgets bot and its systemd service, asking for
the token, channel and world path as it goes.

It does not need a checkout of the modpack. With discord-bot/ sitting next to
it, it installs from there; on a server that only has an azalea-built game
directory, it installs the bot straight from GitHub instead.

Options:
  --no-service      set up the config only, skip systemd entirely
  --config-dir DIR  where mcbot.toml and the state file live (default $CONFIG_DIR)
  --service NAME    systemd unit name, without .service (default $SERVICE)
  --ref REF         branch or tag to install from when there is no checkout (default $REF)
  -h, --help        this

Run it as the user the Minecraft server runs as, not as root. It calls sudo
itself for the few steps that need it.
EOF
}

while [[ $# -gt 0 ]]; do
	case "$1" in
	--no-service) WITH_SERVICE=0 ;;
	--config-dir)
		CONFIG_DIR="${2:?--config-dir needs a path}"
		shift
		;;
	--service)
		SERVICE="${2:?--service needs a name}"
		shift
		;;
	--ref)
		REF="${2:?--ref needs a branch or tag}"
		shift
		;;
	-h | --help)
		usage
		exit 0
		;;
	*) die "unknown option $1, try --help" ;;
	esac
	shift
done

# read's own -p prompt goes to stderr, so these are safe inside $(...).
# A failed read means stdin is closed, and looping on that would spin forever.
no_input() {
	printf '\n' >&2
	die "ran out of input. This script asks questions, so run it from a terminal."
}

# Asks with a default, and keeps asking while the answer is empty.
ask() {
	local prompt="$1" default="${2:-}" answer
	while true; do
		if [[ -n "$default" ]]; then
			read -rp "  $prompt [$default]: " answer || no_input
			answer="${answer:-$default}"
		else
			read -rp "  $prompt: " answer || no_input
		fi
		[[ -n "$answer" ]] && break
		warn "that cannot be empty"
	done
	printf '%s' "$answer"
}

ask_secret() {
	local prompt="$1" answer
	while true; do
		read -rsp "  $prompt: " answer || no_input
		printf '\n' >&2
		[[ -n "$answer" ]] && break
		warn "that cannot be empty"
	done
	printf '%s' "$answer"
}

confirm() {
	local answer
	read -rp "  $1 [y/N]: " answer || no_input
	[[ "$answer" =~ ^[Yy] ]]
}

# ---------------------------------------------------------------- preflight

say "Checking the machine"

[[ $EUID -ne 0 ]] || die "do not run this as root: pipx would install the bot into root's home and the service could not find it. Run it as the user the server runs as."

# The server only ever has the azalea-built game directory, not the repo, so
# having no discord-bot/ next to this script is the normal case there.
if [[ -f "$BOT_DIR/pyproject.toml" ]]; then
	SOURCE=("--editable" "$BOT_DIR")
	SOURCE_DESC="$BOT_DIR"
else
	SOURCE=("git+$REPO@$REF#subdirectory=discord-bot")
	SOURCE_DESC="$REPO at $REF"
	command -v git >/dev/null || die "git is needed to install from $REPO, and there is no discord-bot/ next to this script"
fi

command -v python3 >/dev/null || die "python3 is not installed"

if ! command -v pipx >/dev/null; then
	warn "pipx is not installed"
	if confirm "install it with python3 -m pip install --user pipx?"; then
		python3 -m pip install --user pipx
		python3 -m pipx ensurepath
		die "pipx is installed but not on this shell's PATH yet. Open a new shell and run this script again."
	fi
	die "pipx is needed to install the bot"
fi
ok "pipx $(pipx --version 2>/dev/null || echo present)"

if ((WITH_SERVICE)); then
	command -v systemctl >/dev/null || die "no systemctl here, pass --no-service and run mcbot yourself"
	command -v sudo >/dev/null || die "no sudo here, pass --no-service or set it up by hand"
	sudo -v || die "sudo refused, and the service needs it"
	ok "systemd and sudo"
fi

# ------------------------------------------------------------------ install

say "Installing the bot"
note "from $SOURCE_DESC"

pipx install --force "${SOURCE[@]}" >/dev/null
MCBOT="$(command -v mcbot || echo "$HOME/.local/bin/mcbot")"
[[ -x "$MCBOT" ]] || die "pipx finished but $MCBOT is not executable, something is off"
ok "$("$MCBOT" --version) at $MCBOT"

# ---------------------------------------------------------------- questions

say "The Minecraft server"
note "The bot reads one file: data/tfc_playtime.json inside the world directory."

# An azalea-built server always has azalea-server.json at its root, so look for
# that rather than guessing one hardcoded path.
WORLD_GUESS=""
for BASE in "$HOME" "$HOME/trickfire" /home/trickfire /srv /opt; do
	[[ -d "$BASE" ]] || continue
	FOUND="$(find "$BASE" -maxdepth 3 -name azalea-server.json -print -quit 2>/dev/null || true)"
	if [[ -n "$FOUND" ]]; then
		WORLD_GUESS="$(dirname "$FOUND")/world"
		break
	fi
done
[[ -n "$WORLD_GUESS" || ! -d "$HOME/minecraft/world" ]] || WORLD_GUESS="$HOME/minecraft/world"
WORLD="$(ask "Path to the world directory" "$WORLD_GUESS")"
WORLD="${WORLD%/}"
LEDGER="$WORLD/data/tfc_playtime.json"

if [[ ! -d "$WORLD" ]]; then
	warn "$WORLD does not exist"
	confirm "carry on anyway?" || die "fix the path and run this again"
elif [[ ! -f "$LEDGER" ]]; then
	warn "no $LEDGER yet"
	note "That is expected if the server has not run with tfc-playtime installed, or"
	note "has not reached its first 30-second write. The widgets will say so until it does."
else
	ok "found $LEDGER"
fi

say "Discord"
note "Channel id: turn on Settings > Advanced > Developer Mode, then right-click the"
note "channel and Copy Channel ID. The bot needs View Channel, Send Messages,"
note "Embed Links and Read Message History in it."

while true; do
	CHANNEL="$(ask "Channel id")"
	[[ "$CHANNEL" =~ ^[0-9]{17,20}$ ]] && break
	warn "a channel id is 17 to 20 digits, got \"$CHANNEL\""
done

note "The token is not echoed and is written to a root-owned file, mode 600."
while true; do
	TOKEN="$(ask_secret "Bot token")"
	[[ "$TOKEN" != *[[:space:]]* ]] && break
	warn "that has whitespace in it, so it is probably not the token"
done

# ------------------------------------------------------------------- config

say "Writing the config"

# The service runs as this user and writes the state file next to the config, so
# the directory has to belong to us. Only reach for sudo when it is somewhere we
# genuinely cannot write, which is the normal case for /etc but not for a
# --config-dir under $HOME.
if [[ -d "$CONFIG_DIR" ]]; then
	[[ -w "$CONFIG_DIR" ]] || sudo chown "$(id -un):$(id -gn)" "$CONFIG_DIR"
	ok "$CONFIG_DIR exists"
elif mkdir -p "$CONFIG_DIR" 2>/dev/null; then
	ok "created $CONFIG_DIR"
else
	sudo mkdir -p "$CONFIG_DIR"
	sudo chown "$(id -un):$(id -gn)" "$CONFIG_DIR"
	ok "created $CONFIG_DIR"
fi

CONFIG="$CONFIG_DIR/mcbot.toml"
if [[ -f "$CONFIG" ]]; then
	if confirm "$CONFIG exists, replace it?"; then
		"$MCBOT" init --force --config "$CONFIG" --ledger "$LEDGER" >/dev/null
	else
		note "keeping the existing config, updating only the channel and the world path"
	fi
else
	"$MCBOT" init --config "$CONFIG" --ledger "$LEDGER" >/dev/null
fi

python3 - "$CONFIG" "$CHANNEL" "$LEDGER" <<'PY'
import re
import sys

path, channel, ledger = sys.argv[1], sys.argv[2], sys.argv[3]
with open(path) as f:
    text = f.read()

text = re.sub(r"(?m)^channel\s*=.*$", f"channel = {channel}", text)
text = re.sub(r'(?m)^ledger\s*=.*$', f'ledger = "{ledger}"', text)

with open(path, "w") as f:
    f.write(text)
PY
ok "$CONFIG"

say "Checking it can read the server"
if "$MCBOT" check --config "$CONFIG"; then
	ok "the Minecraft side is fine"
else
	warn "mcbot check could not read the export"
	note "The bot will still run and say the server is unreachable until the file appears."
	confirm "carry on?" || die "stopping here, nothing else has been changed"
fi

# ------------------------------------------------------------------ service

if ((!WITH_SERVICE)); then
	say "Done, without a service"
	note "Run it yourself with:"
	note "  MCBOT_DISCORD_TOKEN=... $MCBOT run --config $CONFIG"
	printf '\n'
	exit 0
fi

say "Installing the service"

ENV_FILE="$CONFIG_DIR/env"
sudo install -m 600 -o root -g root /dev/null "$ENV_FILE"
printf 'MCBOT_DISCORD_TOKEN=%s\n' "$TOKEN" | sudo tee "$ENV_FILE" >/dev/null
ok "$ENV_FILE (root only)"

UNIT="/etc/systemd/system/$SERVICE.service"
sudo tee "$UNIT" >/dev/null <<EOF
[Unit]
Description=TrickFire Minecraft Discord widgets
After=network-online.target
Wants=network-online.target

[Service]
Type=simple
User=$(id -un)
WorkingDirectory=$CONFIG_DIR
EnvironmentFile=$ENV_FILE
ExecStart=$MCBOT run --config "$CONFIG"
Restart=on-failure
RestartSec=10

[Install]
WantedBy=multi-user.target
EOF
ok "$UNIT"

sudo systemctl daemon-reload
sudo systemctl enable "$SERVICE" >/dev/null 2>&1
sudo systemctl restart "$SERVICE"

sleep 4
if sudo systemctl is-active --quiet "$SERVICE"; then
	ok "$SERVICE is running"
	say "Done"
	note "Both messages should appear in the channel within a minute."
	note "Logs:    journalctl -u $SERVICE -f"
	note "Restart: sudo systemctl restart $SERVICE"
	printf '\n'
else
	warn "$SERVICE did not stay up, here is why:"
	printf '\n'
	sudo journalctl -u "$SERVICE" --no-pager -n 30
	exit 1
fi
