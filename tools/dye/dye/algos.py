"""Resource pack tinter"""

from __future__ import annotations

from collections import Counter
from dataclasses import dataclass

import numpy as np

from . import vanilla
from .color import (
    chroma,
    gamut_clip,
    lightness,
    map_lightness,
    oklab_to_rgb,
    parse_hex,
    rgb_to_oklab,
    to_hex,
)


@dataclass
class Settings:
    target: str = "#222431"
    anchor: str | None = None  # none means detect it from the texture
    floor: float = 0.0
    gain: float = 1.0
    shadow: float = 0.7
    chroma_keep: float = 0.85
    chroma_pivot: float = 0.035
    chroma_falloff: float = 1.0
    tolerance: int = 0
    # merge colours within this rgb distance before recolouring, to kill dither
    smooth: float = 0.0
    keep_black: bool = True
    multiply: bool = False


def dominant_colour(rgba: np.ndarray, min_share: float = 0.08) -> tuple[int, int, int] | None:
    opaque = rgba[rgba[..., 3] > 128]
    if opaque.size == 0:
        return None
    counts = Counter(map(tuple, opaque[:, :3].tolist()))
    total = sum(counts.values())
    frequent = [c for c, n in counts.items() if n / total >= min_share]
    if not frequent:
        return counts.most_common(1)[0][0]
    return max(frequent, key=lightness)


def flatten(rgba: np.ndarray, radius: float) -> np.ndarray:
    if radius <= 0:
        return rgba
    out = rgba.copy()
    vis = rgba[..., 3] > 0
    if not vis.any():
        return out
    rgb = rgba[..., :3][vis]
    counts = Counter(map(tuple, rgb.tolist()))
    ordered = [c for c, _ in counts.most_common()]
    arr = np.array(ordered, dtype=np.float64)
    root: dict[tuple, tuple] = {}
    for i, col in enumerate(ordered):
        if i == 0:
            root[col] = col
            continue
        d = np.linalg.norm(arr[:i] - arr[i], axis=1)
        j = int(d.argmin())
        root[col] = root[ordered[j]] if d[j] <= radius else col
    table = np.array([root[c] for c in ordered], dtype=np.uint8)
    index = {c: i for i, c in enumerate(ordered)}
    flat = np.array([index[tuple(p)] for p in rgb.tolist()])
    out[..., :3][vis] = table[flat]
    return out


def _recolour(lab: np.ndarray, s: Settings, anchor_l: float) -> np.ndarray:
    target_rgb = np.array([parse_hex(s.target)], dtype=np.float64)
    t_lab = rgb_to_oklab(target_rgb)[0]
    t_l, t_a, t_b = float(t_lab[0]), float(t_lab[1]), float(t_lab[2])

    new_l = map_lightness(lab[..., 0], anchor_l, t_l, floor=s.floor, gain=s.gain, shadow=s.shadow)

    c = chroma(lab)
    w = np.clip(c / max(s.chroma_pivot, 1e-6), 0.0, 1.0)[..., None]

    falloff = np.clip(new_l / np.maximum(lab[..., 0], 1e-6), 0.0, 1.0) ** s.chroma_falloff
    own = lab[..., 1:3] * s.chroma_keep * falloff[..., None]

    # the target's own tone is not scaled, so the anchor lands on it exactly
    tgt = np.broadcast_to(np.array([t_a, t_b]), own.shape)
    new_ab = (1.0 - w) * tgt + w * own

    return gamut_clip(np.concatenate([new_l[..., None], new_ab], axis=-1))


def tint(rgba: np.ndarray, s: Settings) -> np.ndarray:
    rgba = flatten(rgba, s.smooth)
    out = rgba.copy()
    visible = rgba[..., 3] > 0
    if not visible.any():
        return out

    rgb = rgba[..., :3].astype(np.float64)

    if s.multiply:
        # the literal interpretation: source * target. Flatter, but predictable.
        t = np.array(parse_hex(s.target), dtype=np.float64)
        mixed = rgb * t / 255.0
        out[..., :3] = np.where(visible[..., None], np.round(mixed), rgb).astype(np.uint8)
        return out

    anchor_rgb = parse_hex(s.anchor) if s.anchor else dominant_colour(rgba)
    if anchor_rgb is None:
        return out
    anchor_l = lightness(anchor_rgb)

    lab = rgb_to_oklab(rgb)
    new_rgb = oklab_to_rgb(_recolour(lab, s, anchor_l))
    out[..., :3] = np.where(visible[..., None], np.round(new_rgb), rgb).astype(np.uint8)
    return out


def swap_table(s: Settings) -> dict[tuple[int, int, int], tuple[int, int, int]]:
    anchor_l = lightness(parse_hex(s.anchor or vanilla.ANCHOR))
    names = vanilla.palette(keep_black=s.keep_black)
    if not names:
        return {}
    src = np.array([parse_hex(h) for h in names], dtype=np.float64)
    lab = rgb_to_oklab(src)
    new = oklab_to_rgb(_recolour(lab, s, anchor_l))
    return {
        parse_hex(h): tuple(int(v) for v in np.round(row))
        for h, row in zip(names, new, strict=True)
    }


def swap(rgba: np.ndarray, s: Settings) -> np.ndarray:
    rgba = flatten(rgba, s.smooth)
    out = rgba.copy()
    table = swap_table(s)
    if not table:
        return out

    rgb = rgba[..., :3].astype(np.int16)
    visible = rgba[..., 3] > 0

    if s.tolerance <= 0:
        for src, dst in table.items():
            hit = visible & np.all(rgb == np.array(src, dtype=np.int16), axis=-1)
            out[..., :3][hit] = dst
        return out

    # nearest vanilla grey within tolerance, so anti-aliased edges come along
    srcs = np.array(list(table.keys()), dtype=np.float64)
    dsts = np.array(list(table.values()), dtype=np.float64)
    flat = rgb.reshape(-1, 3).astype(np.float64)
    dist = np.linalg.norm(flat[:, None, :] - srcs[None, :, :], axis=-1)
    best = dist.argmin(axis=1)
    within = dist[np.arange(len(flat)), best] <= s.tolerance
    hit = within.reshape(rgb.shape[:-1]) & visible
    replaced = dsts[best].reshape(rgb.shape)
    out[..., :3] = np.where(hit[..., None], np.round(replaced), rgb).astype(np.uint8)
    return out


ALGORITHMS = {"tint": tint, "swap": swap}


def describe_swap(s: Settings) -> list[tuple[str, str, float, str]]:
    rows = []
    for src, dst in swap_table(s).items():
        h = to_hex(src)
        share, role = vanilla.GREYS.get(h, (0.0, ""))
        rows.append((h, to_hex(dst), share, role))
    return sorted(rows, key=lambda r: -r[2])
