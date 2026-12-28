"""Reading world/data/tfc_playtime.json, the file the tfc-playtime mod writes."""

from __future__ import annotations

import json
import time
from dataclasses import dataclass
from pathlib import Path

SUPPORTED_VERSION = 1


class LedgerError(Exception):
    """The export is missing or unreadable. The widgets say so rather than crash."""


@dataclass(frozen=True)
class Player:
    uuid: str
    name: str
    active_seconds: int
    last_seen: int
    online: bool
    afk: bool
    afk_since: int | None


@dataclass(frozen=True)
class Ledger:
    updated_at: int
    afk_threshold_seconds: int
    players: list[Player]

    @property
    def online(self) -> list[Player]:
        """Online players, the active ones first, each group alphabetical."""
        return sorted(
            (p for p in self.players if p.online),
            key=lambda p: (p.afk, p.name.lower()),
        )

    def top(self, limit: int) -> list[Player]:
        """The mod already sorts by active playtime, but do not rely on it."""
        ranked = sorted(self.players, key=lambda p: p.active_seconds, reverse=True)
        return [p for p in ranked if p.active_seconds > 0][:limit]

    def age_seconds(self) -> int:
        return max(int(time.time()) - self.updated_at, 0)


def read(path: Path) -> Ledger:
    try:
        raw = json.loads(path.read_text())
    except FileNotFoundError:
        raise LedgerError(f"no export at {path} yet") from None
    except (OSError, json.JSONDecodeError) as e:
        raise LedgerError(f"could not read {path}: {e}") from None

    version = raw.get("version")
    if version != SUPPORTED_VERSION:
        raise LedgerError(
            f"{path} is format version {version}, this bot speaks {SUPPORTED_VERSION}"
        )

    players = [
        Player(
            uuid=entry["uuid"],
            name=entry["name"],
            active_seconds=int(entry.get("activeSeconds", 0)),
            last_seen=int(entry.get("lastSeen", 0)),
            online=bool(entry.get("online", False)),
            afk=bool(entry.get("afk", False)),
            afk_since=entry.get("afkSince"),
        )
        for entry in raw.get("players", [])
    ]

    return Ledger(
        updated_at=int(raw.get("updatedAt", 0)),
        afk_threshold_seconds=int(raw.get("afkThresholdSeconds", 0)),
        players=players,
    )
