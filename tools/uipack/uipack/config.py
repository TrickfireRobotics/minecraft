"""Config loading and the workspace layout."""

from __future__ import annotations

import tomllib
from dataclasses import dataclass, field
from pathlib import Path

from .util import die

CONFIG_NAME = "uipack.toml"

# resourcepack format per Minecraft version, used when pack.format is unset
PACK_FORMATS = {
    "1.20.5": 32,
    "1.20.6": 32,
    "1.21": 34,
    "1.21.1": 34,
    "1.21.2": 42,
    "1.21.3": 42,
    "1.21.4": 46,
    "1.21.5": 55,
    "1.21.6": 63,
    "1.21.7": 64,
    "1.21.8": 64,
}

DEFAULT_INCLUDE = [
    "assets/*/textures/gui/**/*.png",
    "assets/*/textures/guis/**/*.png",
    "assets/*/textures/custom_gui/**/*.png",
    "assets/*/textures/screen/**/*.png",
    "assets/*/textures/screens/**/*.png",
    "assets/*/textures/hud/**/*.png",
    "assets/*/textures/container/**/*.png",
    "assets/*/textures/overlay/**/*.png",
    "assets/*/textures/widget/**/*.png",
    "assets/*/textures/slot/**/*.png",
    "assets/*/textures/slots/**/*.png",
    "assets/*/textures/jei/**/*.png",
    "assets/*/textures/wtlib/**/*.png",
    # empty-slot placeholder icons, which mods file under textures/item
    "assets/*/textures/**/empty_*_slot*.png",
    "assets/*/textures/**/empty_slot_*.png",
    "assets/*/textures/**/*_slot_empty.png",
]

DEFAULT_EXCLUDE = [
    # panoramas, logos and splash art, not UI chrome
    "assets/*/textures/gui/title/**",
    "assets/*/textures/gui/presets/**",
    "assets/*/textures/gui/advancements/backgrounds/**",
    # guidebook and wiki art that happens to sit under gui/
    "assets/*/textures/gui/guide/**",
    "assets/*/textures/gui/book/**",
    "assets/*/textures/gui/wiki/**",
]


@dataclass
class PackCfg:
    name: str = "ui-pack"
    description: str = "UI resourcepack"
    mc_version: str = "1.21.1"
    format: int | None = None
    # where the finished zip is written, relative to the pack root
    output: str = "build/resourcepacks"
    # the hand-drawn textures, relative to the pack root
    textures: str = "dark-textures"

    def pack_format(self) -> int:
        if self.format is not None:
            return self.format
        fmt = PACK_FORMATS.get(self.mc_version)
        if fmt is None:
            die(
                f"no known pack_format for Minecraft {self.mc_version}; "
                f"set pack.format in {CONFIG_NAME}"
            )
        return fmt


@dataclass
class ExtractCfg:
    include: list[str] = field(default_factory=lambda: list(DEFAULT_INCLUDE))
    exclude: list[str] = field(default_factory=lambda: list(DEFAULT_EXCLUDE))
    max_pixels: int = 1 << 20  # skip anything bigger than ~1024x1024, almost always art
    namespaces: list[str] = field(default_factory=list)  # empty means all
    skip_namespaces: list[str] = field(default_factory=list)


@dataclass
class SourcesCfg:
    mod_dirs: list[str] = field(default_factory=lambda: ["mods"])
    jar_dirs: list[str] = field(default_factory=list)
    cache: str = ".uipack/jars"
    # pull vanilla's own GUI textures in too, so the pack can stand alone
    vanilla: bool = True


@dataclass
class Config:
    root: Path
    work: Path
    pack: PackCfg
    sources: SourcesCfg
    extract: ExtractCfg

    @property
    def textures_dir(self) -> Path:
        """Where the textures live for hand redrawing. Never written over."""
        return self.root / self.pack.textures

    @property
    def output_dir(self) -> Path:
        return self.root / self.pack.output

    @property
    def manifest_path(self) -> Path:
        return self.work / "uipack.lock.json"

    @property
    def cache_dir(self) -> Path:
        return self.root / self.sources.cache

    @property
    def sheets_dir(self) -> Path:
        return self.work / "sheets"


def find_config(start: Path) -> Path | None:
    for d in [start, *start.parents]:
        candidate = d / CONFIG_NAME
        if candidate.is_file():
            return candidate
        candidate = d / "uipack" / CONFIG_NAME
        if candidate.is_file():
            return candidate
    return None


def _section(data: dict, key: str) -> dict:
    value = data.get(key, {})
    if not isinstance(value, dict):
        die(f"[{key}] in {CONFIG_NAME} must be a table")
    return value


def load(path: Path | None = None, start: Path | None = None) -> Config:
    path = path or find_config(start or Path.cwd())
    if path is None:
        die(f"no {CONFIG_NAME} found; run 'uipack init' first")
    data = tomllib.loads(path.read_text(encoding="utf-8"))

    work = path.parent
    # root is the repo/pack root: one up when the config lives in its own uipack/ dir
    root = work.parent if work.name == "uipack" else work

    def build(cls, section):
        known = set(cls.__dataclass_fields__)
        raw = _section(data, section)
        unknown = set(raw) - known
        if unknown:
            die(f"unknown key(s) in [{section}]: {', '.join(sorted(unknown))}")
        return cls(**raw)

    return Config(
        root=root,
        work=work,
        pack=build(PackCfg, "pack"),
        sources=build(SourcesCfg, "sources"),
        extract=build(ExtractCfg, "extract"),
    )
