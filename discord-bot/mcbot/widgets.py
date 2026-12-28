"""The two embeds.

Both tables are plain code blocks. Discord sets embed text in a proportional
font, so a code block is the only way to get columns that line up, and it has
to be a bare one: Discord does not run syntax highlighting inside an embed, so
an ``ansi`` block renders its escape codes as literal text instead of colour.
That rules out colouring the rows, hence the hollow dot for away.
"""

from __future__ import annotations

import discord

from .ledger import Ledger, Player
from .util import duration

PLAYTIME_COLOUR = discord.Colour(0xFAB387)
ONLINE_COLOUR = discord.Colour(0xA6E3A1)
OFFLINE_COLOUR = discord.Colour(0x585B70)

HERE = "●"  # filled, playing
AWAY = "○"  # hollow, AFK

# minecraft caps names at 16, but a renamed account can still surprise us
NAME_CAP = 16


def _block(lines: list[str]) -> str:
    return "```\n" + "\n".join(lines) + "\n```"


def playtime(ledger: Ledger, top: int) -> discord.Embed:
    """Ranked active playtime. Not time connected: AFK time is not in here."""
    rows = ledger.top(top)

    if not rows:
        return discord.Embed(
            title="Playtime",
            colour=PLAYTIME_COLOUR,
            description="Nobody has any playtime on record yet.",
        )

    names = [p.name[:NAME_CAP] for p in rows]
    times = [duration(p.active_seconds) for p in rows]
    name_width = max(len(n) for n in names)
    time_width = max(len(t) for t in times)

    # no rank column: discord numbers code block lines itself, and the rows are
    # already in rank order, so writing one out just prints every place twice
    lines = [
        f"{names[i].ljust(name_width)}  {times[i].rjust(time_width)}" for i in range(len(rows))
    ]

    return discord.Embed(
        title="Playtime",
        colour=PLAYTIME_COLOUR,
        description=_block(lines),
    )


def online(ledger: Ledger) -> discord.Embed:
    """Who is on the server now, and who is only technically on it."""
    players = ledger.online
    here = [p for p in players if not p.afk]
    away = [p for p in players if p.afk]

    if not players:
        return discord.Embed(
            title="Online",
            colour=OFFLINE_COLOUR,
            description="Nobody is online right now.",
        )

    summary = f"**{len(here)}** playing"
    if away:
        summary += f"  ·  **{len(away)}** away"

    name_width = max(len(p.name[:NAME_CAP]) for p in players)
    lines = [_online_row(p, name_width, ledger.updated_at) for p in here + away]

    return discord.Embed(
        title="Online",
        colour=ONLINE_COLOUR if here else OFFLINE_COLOUR,
        description=f"{summary}\n{_block(lines)}",
    )


def _online_row(player: Player, name_width: int, now: int) -> str:
    name = player.name[:NAME_CAP]

    if not player.afk:
        return f"{HERE}  {name}"

    note = ""
    if player.afk_since:
        note = f"  away {duration(max(now - player.afk_since, 0))}"
    return f"{AWAY}  {name.ljust(name_width)}{note}".rstrip()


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
