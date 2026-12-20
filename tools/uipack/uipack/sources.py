"""Work out which jars to read and make sure they are on disk."""

from __future__ import annotations

from dataclasses import dataclass
from pathlib import Path

from .config import Config
from .util import die, download, glob_to_regex, http_json, info, read_json, sha512_file, warn

VERSION_MANIFEST = "https://launchermeta.mojang.com/mc/game/version_manifest_v2.json"


@dataclass
class Jar:
    slug: str
    path: Path
    filename: str


def _from_metadata(cfg: Config) -> list[tuple[str, dict]]:
    """Read azalea-style one-json-per-project metadata out of the configured dirs."""
    entries: list[tuple[str, dict]] = []
    for rel in cfg.sources.mod_dirs:
        d = cfg.root / rel
        if not d.is_dir():
            warn(f"source dir {rel} does not exist, skipping")
            continue
        for f in sorted(d.glob("*.json")):
            try:
                data = read_json(f)
            except ValueError as e:
                warn(f"{f.name}: not valid json ({e})")
                continue
            if "file" not in data or "url" not in data.get("file", {}):
                continue
            entries.append((data.get("slug") or f.stem, data))
    return entries


def resolve(cfg: Config, only: list[str] | None = None, offline: bool = False) -> list[Jar]:
    """Return every jar to scan, downloading into the cache when needed.

    Jars named directly in sources.jar_dirs are used as-is. Anything described by
    metadata is fetched from its recorded URL and checked against its sha512.
    """
    jars: list[Jar] = []
    seen: set[str] = set()

    if cfg.sources.vanilla and (not only or _wanted("minecraft", "minecraft", only)):
        van = vanilla_jar(cfg)
        jars.append(Jar(slug="minecraft", path=van, filename=van.name))
        seen.add(van.name)

    for rel in cfg.sources.jar_dirs:
        d = (cfg.root / rel) if not Path(rel).is_absolute() else Path(rel)
        if not d.is_dir():
            warn(f"jar dir {rel} does not exist, skipping")
            continue
        for f in sorted(d.glob("*.jar")):
            slug = f.stem
            if only and not _wanted(slug, f.name, only):
                continue
            jars.append(Jar(slug=slug, path=f, filename=f.name))
            seen.add(f.name)

    cache = cfg.cache_dir
    pending = []
    for slug, data in _from_metadata(cfg):
        fi = data["file"]
        name = fi.get("filename") or fi["url"].rsplit("/", 1)[-1]
        if name in seen or not name.endswith(".jar"):
            continue
        if only and not _wanted(slug, name, only):
            continue
        dest = cache / name
        if dest.is_file():
            jars.append(Jar(slug=slug, path=dest, filename=name))
        else:
            pending.append((slug, name, dest, fi))
        seen.add(name)

    if pending:
        if offline:
            die(f"{len(pending)} jar(s) missing from the cache and --offline was given")
        info(f"downloading {len(pending)} jar(s) to {cache.relative_to(cfg.root)}")
        for slug, name, dest, fi in pending:
            download(fi["url"], dest, label=name)
            want = fi.get("sha512")
            if want and sha512_file(dest) != want:
                dest.unlink()
                die(f"{name}: sha512 mismatch, refusing to use it")
            jars.append(Jar(slug=slug, path=dest, filename=name))

    jars.sort(key=lambda j: j.slug)
    return jars


def _wanted(slug: str, filename: str, only: list[str]) -> bool:
    """Match a selector against a mod exactly, or as a glob when it has a wildcard."""
    slug_l, file_l = slug.lower(), filename.lower()
    for raw in only:
        o = raw.lower()
        if any(ch in o for ch in "*?"):
            if glob_to_regex(o).match(slug_l) or glob_to_regex(o).match(file_l):
                return True
        elif o in (slug_l, file_l):
            return True
    return False


def vanilla_jar(cfg: Config, mc_version: str | None = None) -> Path:
    """Download the vanilla client jar for the pack's Minecraft version."""
    version = mc_version or cfg.pack.mc_version
    dest = cfg.cache_dir / f"minecraft-client-{version}.jar"
    if dest.is_file():
        return dest
    info(f"fetching vanilla client jar for {version}")
    manifest = http_json(VERSION_MANIFEST)
    entry = next((v for v in manifest["versions"] if v["id"] == version), None)
    if entry is None:
        die(f"Minecraft {version} is not in Mojang's version manifest")
    meta = http_json(entry["url"])
    download(meta["downloads"]["client"]["url"], dest, label=dest.name)
    return dest
