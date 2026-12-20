"""Pull GUI textures out of mod jars into the hand-drawing tree.

Strictly additive: a file that already exists is never written over and nothing
is ever deleted, so redrawn work is safe across any number of reruns.
"""

from __future__ import annotations

import io
import zipfile
from dataclasses import dataclass, field

from PIL import Image

from .config import Config
from .manifest import Entry, Manifest
from .sources import Jar
from .util import bold, dim, info, matches_any, ok, sha256_bytes, sha256_file, warn


@dataclass
class Result:
    added: list[str] = field(default_factory=list)
    kept: int = 0
    refreshed: list[str] = field(default_factory=list)
    upstream_changed: list[str] = field(default_factory=list)
    skipped_big: int = 0
    scanned_jars: int = 0


def _namespace(entry: str) -> str:
    parts = entry.split("/")
    return parts[1] if len(parts) > 2 else ""


def _candidates(zf: zipfile.ZipFile, cfg: Config) -> list[str]:
    out = []
    for name in zf.namelist():
        if name.endswith("/") or not name.endswith(".png"):
            continue
        if not matches_any(name, cfg.extract.include):
            continue
        if matches_any(name, cfg.extract.exclude):
            continue
        ns = _namespace(name)
        if cfg.extract.namespaces and ns not in cfg.extract.namespaces:
            continue
        if ns in cfg.extract.skip_namespaces:
            continue
        out.append(name)
    return sorted(out)


def run(
    cfg: Config,
    jars: list[Jar],
    manifest: Manifest,
    refresh: bool = False,
    verbose: bool = False,
) -> Result:
    """Add any texture not already on disk. Existing files are left exactly alone."""
    result = Result(scanned_jars=len(jars))
    dest_root = cfg.textures_dir
    dest_root.mkdir(parents=True, exist_ok=True)

    for jar in jars:
        try:
            zf = zipfile.ZipFile(jar.path)
        except zipfile.BadZipFile:
            warn(f"{jar.filename}: not a readable zip, skipping")
            continue
        with zf:
            names = _candidates(zf, cfg)
            if not names:
                continue
            members = set(zf.namelist())
            found = 0
            for name in names:
                data = zf.read(name)
                try:
                    with Image.open(io.BytesIO(data)) as im:
                        width, height = im.size
                except Exception as e:  # noqa: BLE001 - a broken png is just skipped
                    warn(f"{jar.filename}:{name} is not a readable png ({e})")
                    continue
                if width * height > cfg.extract.max_pixels:
                    result.skipped_big += 1
                    continue

                key = name[len("assets/") :]  # <ns>/textures/gui/...
                sha = sha256_bytes(data)
                dest = dest_root / key
                prev = manifest.textures.get(key)
                meta_name = name + ".mcmeta"
                has_meta = meta_name in members

                if dest.is_file():
                    untouched = prev is not None and sha256_file(dest) == prev.src_sha
                    if sha != (prev.src_sha if prev else sha):
                        result.upstream_changed.append(key)
                    if refresh and untouched and sha != prev.src_sha:
                        # safe to update: the file is still exactly what we pulled
                        dest.write_bytes(data)
                        result.refreshed.append(key)
                        src_sha = sha
                    else:
                        result.kept += 1
                        src_sha = prev.src_sha if prev else sha256_file(dest)
                else:
                    dest.parent.mkdir(parents=True, exist_ok=True)
                    dest.write_bytes(data)
                    result.added.append(key)
                    src_sha = sha

                # a nine-slice sprite renders stretched without its sidecar
                meta_dest = dest_root / (key + ".mcmeta")
                if has_meta and not meta_dest.is_file():
                    meta_dest.write_bytes(zf.read(meta_name))

                manifest.textures[key] = Entry(
                    mod=jar.slug,
                    source=jar.filename,
                    src_sha=src_sha,
                    upstream_sha=sha,
                    mcmeta=has_meta,
                    width=width,
                    height=height,
                )
                found += 1
            if verbose and found:
                print(f"   {jar.slug:<34} {dim(str(found) + ' textures')}")

    result.added.sort()
    result.refreshed.sort()
    result.upstream_changed.sort()
    return result


def report(cfg: Config, result: Result, manifest: Manifest) -> None:
    rel = cfg.pack.textures
    info(f"scanned {result.scanned_jars} jars")
    if result.added:
        ok(f"added {bold(str(len(result.added)))} new texture(s) to {rel}/")
    else:
        ok(f"nothing new, {rel}/ is up to date")
    if result.kept:
        print(f"   {dim(f'{result.kept} already there, left untouched')}")
    if result.refreshed:
        print(f"   refreshed {len(result.refreshed)} untouched original(s)")
    if result.skipped_big:
        print(f"   {dim(f'skipped {result.skipped_big} oversized image(s)')}")

    stale = manifest.stale(cfg.textures_dir)
    if stale:
        warn(f"{len(stale)} redrawn texture(s) changed upstream, see 'uipack stale'")


def by_mod(manifest: Manifest) -> dict[str, list[str]]:
    groups: dict[str, list[str]] = {}
    for key, entry in manifest.textures.items():
        groups.setdefault(entry.mod, []).append(key)
    for keys in groups.values():
        keys.sort()
    return groups
