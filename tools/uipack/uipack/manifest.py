"""Lockfile recording what each texture looked like in its jar when it was pulled."""

from __future__ import annotations

from dataclasses import asdict, dataclass, field
from pathlib import Path

from .util import read_json, sha256_file, write_json

REDRAWN = "redrawn"
UNTOUCHED = "untouched"
GONE = "gone"

VERSION = 2


@dataclass
class Entry:
    mod: str
    source: str
    # sha of the png as it was in the jar when pulled, so an edit is detectable
    src_sha: str
    # sha of the png currently in the jar, differs once the mod updates
    upstream_sha: str = ""
    mcmeta: bool = False
    width: int = 0
    height: int = 0


@dataclass
class Manifest:
    path: Path
    textures: dict[str, Entry] = field(default_factory=dict)

    @classmethod
    def load(cls, path: Path) -> Manifest:
        if not path.is_file():
            return cls(path=path)
        data = read_json(path)
        if data.get("version") != VERSION:
            # older schema, start clean rather than guess
            return cls(path=path)
        known = set(Entry.__dataclass_fields__)
        textures = {
            key: Entry(**{k: v for k, v in raw.items() if k in known})
            for key, raw in data.get("textures", {}).items()
        }
        return cls(path=path, textures=textures)

    def save(self) -> None:
        write_json(
            self.path,
            {
                "version": VERSION,
                "textures": {k: asdict(v) for k, v in sorted(self.textures.items())},
            },
        )

    def classify(self, key: str, textures_dir: Path) -> str:
        """redrawn once the file differs from what came out of the jar."""
        entry = self.textures.get(key)
        path = textures_dir / key
        if not path.is_file():
            return GONE
        if entry is None:
            return REDRAWN  # not from any jar we know, so it is the user's own
        return UNTOUCHED if sha256_file(path) == entry.src_sha else REDRAWN

    def redrawn(self, textures_dir: Path) -> list[str]:
        on_disk = (
            {str(p.relative_to(textures_dir)) for p in textures_dir.rglob("*.png") if p.is_file()}
            if textures_dir.is_dir()
            else set()
        )
        return sorted(k for k in on_disk if self.classify(k, textures_dir) == REDRAWN)

    def stale(self, textures_dir: Path) -> list[str]:
        """Redrawn textures whose mod shipped a different original since."""
        return sorted(
            key
            for key, e in self.textures.items()
            if e.upstream_sha
            and e.upstream_sha != e.src_sha
            and self.classify(key, textures_dir) == REDRAWN
        )

    def summary(self, textures_dir: Path) -> dict[str, int]:
        counts = {REDRAWN: 0, UNTOUCHED: 0}
        if not textures_dir.is_dir():
            return counts
        for p in textures_dir.rglob("*.png"):
            state = self.classify(str(p.relative_to(textures_dir)), textures_dir)
            if state in counts:
                counts[state] += 1
        return counts
