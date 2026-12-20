"""Zip the hand-drawn textures into a resourcepack, plus status and contact sheets."""

from __future__ import annotations

import math
import zipfile
from dataclasses import dataclass
from pathlib import Path

from PIL import Image, ImageDraw

from .config import Config
from .manifest import REDRAWN, UNTOUCHED, Manifest
from .util import bold, dim, info, warn


@dataclass
class BuildResult:
    path: Path
    textures: int
    sidecars: int
    skipped_untouched: int


def _pack_meta(cfg: Config) -> bytes:
    import json

    return (
        json.dumps(
            {
                "pack": {
                    "pack_format": cfg.pack.pack_format(),
                    "description": cfg.pack.description,
                }
            },
            indent=2,
        )
        + "\n"
    ).encode("utf-8")


def zip_pack(
    cfg: Config,
    manifest: Manifest,
    out_path: Path | None = None,
    everything: bool = False,
) -> BuildResult:
    """Build the pack from the textures you have actually redrawn.

    Shipping a texture that still matches the mod's own file would override it
    with an identical copy, so those are left out unless `everything` is set.
    """
    src_root = cfg.textures_dir
    if not src_root.is_dir():
        from .util import die

        die(f"{cfg.pack.textures}/ does not exist, run 'uipack pull' first")

    name = f"{cfg.pack.name}-{cfg.pack.mc_version}.zip"
    dest = out_path or (cfg.output_dir / name)
    dest.parent.mkdir(parents=True, exist_ok=True)

    wanted: list[str] = []
    skipped = 0
    for p in sorted(src_root.rglob("*.png")):
        key = str(p.relative_to(src_root))
        if everything or manifest.classify(key, src_root) == REDRAWN:
            wanted.append(key)
        else:
            skipped += 1

    sidecars = 0
    with zipfile.ZipFile(dest, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as zf:

        def put(arcname: str, data: bytes) -> None:
            zi = zipfile.ZipInfo(arcname, date_time=(1980, 1, 1, 0, 0, 0))
            zi.compress_type = zipfile.ZIP_DEFLATED
            zi.external_attr = 0o644 << 16
            zf.writestr(zi, data)

        put("pack.mcmeta", _pack_meta(cfg))
        icon = cfg.work / "pack.png"
        if icon.is_file():
            put("pack.png", icon.read_bytes())
        for key in wanted:
            put(f"assets/{key}", (src_root / key).read_bytes())
            meta = src_root / (key + ".mcmeta")
            if meta.is_file():
                put(f"assets/{key}.mcmeta", meta.read_bytes())
                sidecars += 1

    return BuildResult(
        path=dest, textures=len(wanted), sidecars=sidecars, skipped_untouched=skipped
    )


def status(cfg: Config, manifest: Manifest, per_mod: bool = False) -> None:
    src_root = cfg.textures_dir
    counts = manifest.summary(src_root)
    total = counts[REDRAWN] + counts[UNTOUCHED]
    if not total:
        warn(f"nothing in {cfg.pack.textures}/ yet, run 'uipack pull'")
        return

    pct = counts[REDRAWN] * 100 // total
    info(f"{bold(str(total))} textures in {cfg.pack.textures}/")
    print(f"   redrawn      {counts[REDRAWN]:>5}   {pct}%")
    print(f"   untouched    {counts[UNTOUCHED]:>5}")

    stale = manifest.stale(src_root)
    if stale:
        warn(f"{len(stale)} redrawn texture(s) are out of date with their mod")

    if per_mod:
        rows: dict[str, list[int]] = {}
        for p in src_root.rglob("*.png"):
            key = str(p.relative_to(src_root))
            entry = manifest.textures.get(key)
            mod = entry.mod if entry else key.split("/")[0]
            row = rows.setdefault(mod, [0, 0])
            row[0 if manifest.classify(key, src_root) == REDRAWN else 1] += 1
        print()
        print(f"   {'mod':<34}{'redrawn':>9}{'left':>7}")
        for mod, (done, left) in sorted(rows.items(), key=lambda kv: (-kv[1][1], kv[0])):
            mark = dim("done") if not left else ""
            print(f"   {mod:<34}{done:>9}{left:>7}  {mark}")


def contact_sheet(cfg: Config, manifest: Manifest, mod: str, cell: int = 96) -> Path:
    """Render every texture of one mod onto one image, to see the set at a glance."""
    src_root = cfg.textures_dir
    groups = {}
    for p in src_root.rglob("*.png"):
        key = str(p.relative_to(src_root))
        entry = manifest.textures.get(key)
        groups.setdefault(entry.mod if entry else key.split("/")[0], []).append(key)
    keys = sorted(groups.get(mod, []))
    if not keys:
        warn(f"no textures for '{mod}'")
        raise SystemExit(1)

    cols = min(8, max(1, math.ceil(math.sqrt(len(keys)))))
    rows = math.ceil(len(keys) / cols)
    pad, label_h = 8, 14
    cw, ch = cell + pad, cell + pad + label_h

    sheet = Image.new("RGBA", (cols * cw + pad, rows * ch + pad), (24, 24, 27, 255))
    draw = ImageDraw.Draw(sheet)

    for i, key in enumerate(keys):
        path = src_root / key
        if not path.is_file():
            continue
        with Image.open(path) as im:
            tile = im.convert("RGBA")
        scale = min(cell / tile.width, cell / tile.height, 8)
        tile = tile.resize(
            (max(1, int(tile.width * scale)), max(1, int(tile.height * scale))),
            Image.NEAREST,
        )
        x = pad + (i % cols) * cw + (cell - tile.width) // 2
        y = pad + (i // cols) * ch + (cell - tile.height) // 2
        sheet.alpha_composite(tile, (x, y))
        done = manifest.classify(key, src_root) == REDRAWN
        draw.text(
            (pad + (i % cols) * cw, pad + (i // cols) * ch + cell + 2),
            ("* " if done else "") + Path(key).stem[:15],
            fill=(120, 200, 140, 255) if done else (150, 150, 155, 255),
        )

    dest = cfg.sheets_dir / f"{mod}.png"
    dest.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(dest)
    return dest
