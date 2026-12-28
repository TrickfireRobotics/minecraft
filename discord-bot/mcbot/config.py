"""Config loading. The token never lives in the file."""

from __future__ import annotations

import os
import tomllib
from dataclasses import dataclass
from pathlib import Path

from .util import die

CONFIG_NAME = "mcbot.toml"
TOKEN_ENV = "MCBOT_DISCORD_TOKEN"

TEMPLATE = """# mcbot - playtime and online-player widgets for the Minecraft server
# The bot token goes in the {token_env} environment variable, never in here.

# tfc-playtime's export, written by the Minecraft server
ledger = "{ledger}"

[discord]
# the channel both widgets live in
channel = 0
# where the two message ids are remembered between restarts
state = "{state}"

[widgets]
# seconds between rewrites of both messages
interval = 60
# how many players the playtime board lists
top = 15
# minutes without a fresh export before the widgets call the server offline
stale_after = 3
"""


@dataclass(frozen=True)
class Config:
    ledger: Path
    channel: int
    state: Path
    interval: int
    top: int
    stale_after: int
    token: str

    @property
    def stale_after_seconds(self) -> int:
        return self.stale_after * 60


def find(explicit: str | None) -> Path:
    """The config path given, or mcbot.toml in the working directory."""
    if explicit:
        return Path(explicit).expanduser().resolve()
    return Path.cwd() / CONFIG_NAME


def ledger_path(path: Path) -> Path:
    """Just the export path, for commands that have no business needing a token."""
    if not path.is_file():
        die(f"no {path}, run `mcbot init` to write one")

    raw = tomllib.loads(path.read_text())
    ledger = raw.get("ledger")
    if not ledger:
        die(f"{path} has no `ledger` path")
    return Path(ledger).expanduser()


def load(path: Path) -> Config:
    if not path.is_file():
        die(f"no {path}, run `mcbot init` to write one")

    try:
        raw = tomllib.loads(path.read_text())
    except tomllib.TOMLDecodeError as e:
        die(f"{path} is not valid TOML: {e}")

    discord_section = raw.get("discord", {})
    widgets = raw.get("widgets", {})

    ledger = raw.get("ledger")
    if not ledger:
        die(f"{path} has no `ledger` path")

    channel = discord_section.get("channel", 0)
    if not channel:
        die(f"{path} has no `discord.channel`, set it to the channel the widgets live in")

    token = os.environ.get(TOKEN_ENV, "").strip()
    if not token:
        die(f"{TOKEN_ENV} is not set")

    state = discord_section.get("state") or str(path.with_name("mcbot-state.json"))

    return Config(
        ledger=Path(ledger).expanduser(),
        channel=int(channel),
        state=Path(state).expanduser(),
        interval=max(int(widgets.get("interval", 60)), 15),
        top=max(int(widgets.get("top", 15)), 1),
        stale_after=max(int(widgets.get("stale_after", 3)), 1),
        token=token,
    )
