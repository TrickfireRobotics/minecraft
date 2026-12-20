"""Loading, saving and the before/after preview grid."""

from __future__ import annotations

from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

from .algos import ALGORITHMS, Settings
from .color import parse_hex


def load(path: Path) -> np.ndarray:
    with Image.open(path) as im:
        return np.array(im.convert("RGBA"))


def save(path: Path, rgba: np.ndarray) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(rgba, mode="RGBA").save(path, format="PNG", optimize=True)


def iter_pngs(paths: list[str]) -> list[Path]:
    """Expand files, directories and globs into a sorted list of pngs."""
    out: list[Path] = []
    for raw in paths:
        p = Path(raw)
        if p.is_dir():
            out.extend(sorted(p.rglob("*.png")))
        elif p.is_file():
            out.append(p)
        else:
            parent = p.parent if str(p.parent) else Path()
            out.extend(sorted(parent.glob(p.name)))
    seen, unique = set(), []
    for p in out:
        key = p.resolve()
        if key not in seen:
            seen.add(key)
            unique.append(p)
    return unique


def _checker(size: tuple[int, int], a=(38, 38, 42), b=(30, 30, 34), step=8) -> Image.Image:
    w, h = size
    bg = Image.new("RGBA", size, (*a, 255))
    d = ImageDraw.Draw(bg)
    for y in range(0, h, step):
        for x in range(0, w, step):
            if (x // step + y // step) % 2:
                d.rectangle([x, y, x + step - 1, y + step - 1], fill=(*b, 255))
    return bg


def preview(
    path: Path, settings: Settings, variants: list[tuple[str, Settings]], scale: int = 4
) -> Image.Image:
    """One image comparing the original against each variant, side by side."""
    src = load(path)
    h, w = src.shape[:2]
    cell_w, cell_h = w * scale, h * scale
    pad, label_h = 12, 16

    panels: list[tuple[str, np.ndarray]] = [("original", src)]
    for name, s in variants:
        algo = ALGORITHMS[s_algo(name)]
        panels.append((name, algo(src, s)))

    cols = len(panels)
    sheet = Image.new(
        "RGBA",
        (cols * (cell_w + pad) + pad, cell_h + label_h + 2 * pad),
        (*parse_hex("#17171b"), 255),
    )
    draw = ImageDraw.Draw(sheet)
    for i, (name, data) in enumerate(panels):
        tile = Image.fromarray(data, mode="RGBA").resize((cell_w, cell_h), Image.NEAREST)
        x = pad + i * (cell_w + pad)
        board = _checker((cell_w, cell_h))
        board.alpha_composite(tile)
        sheet.paste(board, (x, pad + label_h))
        draw.text((x, pad - 2), name[:40], fill=(200, 200, 210, 255))
    return sheet


def s_algo(label: str) -> str:
    """Variant labels look like 'tint' or 'tint gain=2.0'."""
    return label.split()[0]
