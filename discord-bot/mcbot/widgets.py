"""The two embeds.

Everything goes in the description rather than in fields: Discord rejects a
field with an empty name, and the stamp wants to be the last line of whatever
the widget ended up saying.
"""

from __future__ import annotations

import discord

from .ledger import Ledger, Player
from .util import duration

PLAYTIME_COLOUR = discord.Colour(0xE8A33D)
ONLINE_COLOUR = discord.Colour(0x19A24A)
OFFLINE_COLOUR = discord.Colour(0x5B5B5B)

RANKS = ["🥇", "🥈", "🥉"]


def _stamp(ledger: Ledger) -> str:
    return f"-# updated <t:{ledger.updated_at}:R>"


def playtime(ledger: Ledger, top: int) -> discord.Embed:
    """Ranked active playtime. Not time connected: AFK time is not in here."""
    rows = ledger.top(top)
    minutes = ledger.afk_threshold_seconds // 60

    body = (
        "Nobody has any playtime on record yet."
        if not rows
        else "\n".join(_playtime_row(i, p) for i, p in enumerate(rows))
    )

    embed = discord.Embed(
        title="Playtime",
        colour=PLAYTIME_COLOUR,
        description=f"{body}\n\n{_stamp(ledger)}",
    )
    embed.set_footer(
        text=f"Time spent playing, not time connected. AFK after {minutes} minutes idle."
    )
    return embed


def _playtime_row(index: int, player: Player) -> str:
    rank = RANKS[index] if index < len(RANKS) else f"`{index + 1:>2}.`"
    name = f"**{player.name}**" if index < len(RANKS) else player.name
    return f"{rank} {name} — {duration(player.active_seconds)}"


def online(ledger: Ledger) -> discord.Embed:
    """Who is on the server now, and who is only technically on it."""
    players = ledger.online
    here = [p for p in players if not p.afk]
    away = [p for p in players if p.afk]

    if not players:
        return discord.Embed(
            title="Online",
            colour=OFFLINE_COLOUR,
            description=f"Nobody is online right now.\n\n{_stamp(ledger)}",
        )

    title = f"Online — {len(here)} playing"
    if away:
        title += f", {len(away)} AFK"

    lines = [f"🟢 **{p.name}**" for p in here]
    if away:
        if lines:
            lines.append("")
        lines.extend(_afk_row(p) for p in away)

    return discord.Embed(
        title=title,
        colour=ONLINE_COLOUR,
        description="\n".join(lines) + f"\n\n{_stamp(ledger)}",
    )


def _afk_row(player: Player) -> str:
    if player.afk_since:
        return f"💤 {player.name} — away since <t:{player.afk_since}:R>"
    return f"💤 {player.name}"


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
