"""The two embeds.

Both tables are ANSI code blocks. Discord renders embed text in a proportional
font, so a code block is the only way to get columns that line up, and the
`ansi` variant keeps colour on top of that. The dots read the same way the
`services` command on the server does, on purpose.
"""

from __future__ import annotations

import discord

from .ledger import Ledger, Player
from .util import duration

PLAYTIME_COLOUR = discord.Colour(0xFAB387)
ONLINE_COLOUR = discord.Colour(0xA6E3A1)
OFFLINE_COLOUR = discord.Colour(0x585B70)

RESET = "\u001b[0m"
BOLD = "\u001b[1m"
GREY = "\u001b[0;30m"
GREEN = "\u001b[0;32m"
GOLD = "\u001b[0;33m"

# minecraft caps names at 16, but a renamed account can still surprise us
NAME_CAP = 16
HIGHLIGHT = 3


def _block(lines: list[str]) -> str:
    return "```ansi\n" + "\n".join(lines) + "\n```"


def _stamp(ledger: Ledger) -> str:
    return f"-# updated <t:{ledger.updated_at}:R>"


def playtime(ledger: Ledger, top: int) -> discord.Embed:
    """Ranked active playtime. Not time connected: AFK time is not in here."""
    rows = ledger.top(top)
    minutes = ledger.afk_threshold_seconds // 60

    if not rows:
        body = "Nobody has any playtime on record yet."
    else:
        names = [p.name[:NAME_CAP] for p in rows]
        times = [duration(p.active_seconds) for p in rows]
        rank_width = len(str(len(rows)))
        name_width = max(len(n) for n in names)
        time_width = max(len(t) for t in times)
        body = _block(
            [
                _playtime_row(i, names[i], times[i], rank_width, name_width, time_width)
                for i in range(len(rows))
            ]
        )

    embed = discord.Embed(
        title="Playtime",
        colour=PLAYTIME_COLOUR,
        description=f"{body}\n{_stamp(ledger)}",
    )
    embed.set_footer(text=f"Active time only. {minutes} minutes idle stops the clock.")
    return embed


def _playtime_row(
    index: int,
    name: str,
    time: str,
    rank_width: int,
    name_width: int,
    time_width: int,
) -> str:
    rank = str(index + 1).rjust(rank_width)
    pad = " " * (name_width - len(name))
    shown = f"{BOLD}{name}{RESET}" if index < HIGHLIGHT else name
    return f"  {GREY}{rank}{RESET}  {shown}{pad}  {GOLD}{time.rjust(time_width)}{RESET}"


def online(ledger: Ledger) -> discord.Embed:
    """Who is on the server now, and who is only technically on it."""
    players = ledger.online
    here = [p for p in players if not p.afk]
    away = [p for p in players if p.afk]

    if not players:
        return discord.Embed(
            title="Online",
            colour=OFFLINE_COLOUR,
            description=f"Nobody is online right now.\n{_stamp(ledger)}",
        )

    summary = f"**{len(here)}** playing"
    if away:
        summary += f"  ·  **{len(away)}** away"

    name_width = max(len(p.name[:NAME_CAP]) for p in players)
    lines = [_online_row(p, name_width, ledger.updated_at) for p in here + away]

    return discord.Embed(
        title="Online",
        colour=ONLINE_COLOUR if here else OFFLINE_COLOUR,
        description=f"{summary}\n{_block(lines)}\n{_stamp(ledger)}",
    )


def _online_row(player: Player, name_width: int, now: int) -> str:
    name = player.name[:NAME_CAP]

    if not player.afk:
        return f"  {GREEN}●{RESET}  {name}"

    row = f"  {GREY}●  {name}"
    if player.afk_since:
        row += " " * (name_width - len(name))
        row += f"  away {duration(max(now - player.afk_since, 0))}"
    return row + RESET


def unavailable(reason: str) -> discord.Embed:
    """Shown in both widgets when there is no usable export to read."""
    return discord.Embed(
        title="Server unreachable",
        colour=OFFLINE_COLOUR,
        description=f"No fresh playtime data: {reason}",
    )


def stale(ledger: Ledger) -> discord.Embed:
    return discord.Embed(
        title="Server offline",
        colour=OFFLINE_COLOUR,
        description=f"The Minecraft server last reported in <t:{ledger.updated_at}:R>.",
    )
