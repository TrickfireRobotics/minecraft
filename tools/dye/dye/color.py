"""Oklab colour maths.

Everything works in Oklab because it is perceptually uniform: moving lightness
there keeps a colour looking like itself, which is the whole point when the job
is darkening artwork without muddying it. sRGB and HSL both fail at that.
"""

from __future__ import annotations

import numpy as np

RGB = tuple[int, int, int]


def parse_hex(value: str) -> RGB:
    s = value.strip().lstrip("#")
    if len(s) == 3:
        s = "".join(c * 2 for c in s)
    if len(s) != 6 or any(c not in "0123456789abcdefABCDEF" for c in s):
        raise ValueError(f"'{value}' is not a #rrggbb colour")
    return int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16)


def to_hex(rgb) -> str:
    r, g, b = (round(float(c)) for c in rgb[:3])
    return f"#{r:02x}{g:02x}{b:02x}"


def srgb_to_linear(c: np.ndarray) -> np.ndarray:
    c = np.asarray(c, dtype=np.float64)
    return np.where(c <= 0.04045, c / 12.92, ((c + 0.055) / 1.055) ** 2.4)


def linear_to_srgb(c: np.ndarray) -> np.ndarray:
    c = np.clip(np.asarray(c, dtype=np.float64), 0.0, 1.0)
    return np.where(c <= 0.0031308, c * 12.92, 1.055 * c ** (1 / 2.4) - 0.055)


_M1 = np.array(
    [
        [0.4122214708, 0.5363325363, 0.0514459929],
        [0.2119034982, 0.6806995451, 0.1073969566],
        [0.0883024619, 0.2817188376, 0.6299787005],
    ]
)
_M2 = np.array(
    [
        [0.2104542553, 0.7936177850, -0.0040720468],
        [1.9779984951, -2.4285922050, 0.4505937099],
        [0.0259040371, 0.7827717662, -0.8086757660],
    ]
)
_M2_INV = np.linalg.inv(_M2)
_M1_INV = np.linalg.inv(_M1)


def rgb_to_oklab(rgb: np.ndarray) -> np.ndarray:
    """rgb in 0..255, any leading shape, last axis 3. Returns L, a, b."""
    lin = srgb_to_linear(np.asarray(rgb, dtype=np.float64) / 255.0)
    lms = lin @ _M1.T
    # cube root keeps the sign, though linear rgb should never be negative here
    lms = np.cbrt(np.maximum(lms, 0.0))
    return lms @ _M2.T


def oklab_to_rgb(lab: np.ndarray) -> np.ndarray:
    """Inverse of rgb_to_oklab, clipped back into 0..255."""
    lms = np.asarray(lab, dtype=np.float64) @ _M2_INV.T
    lin = (lms**3) @ _M1_INV.T
    return linear_to_srgb(lin) * 255.0


def _in_gamut(lab: np.ndarray, eps: float = 1e-4) -> np.ndarray:
    lms = lab @ _M2_INV.T
    lin = (lms**3) @ _M1_INV.T
    return np.all((lin >= -eps) & (lin <= 1.0 + eps), axis=-1)


def gamut_clip(lab: np.ndarray, steps: int = 12) -> np.ndarray:
    """Pull a/b toward the grey axis until the colour fits in sRGB.

    Converting straight back and letting each channel clip is what turns a dark
    red into pure #490000: the channels saturate independently and the hue
    lurches. Scaling chroma instead keeps the hue and lightness and just makes
    the colour less vivid, which is what darkening should do anyway.
    """
    lab = np.asarray(lab, dtype=np.float64)
    ok = _in_gamut(lab)
    if ok.all():
        return lab

    lo = np.zeros(lab.shape[:-1])
    hi = np.ones(lab.shape[:-1])
    for _ in range(steps):
        mid = (lo + hi) / 2
        trial = lab.copy()
        trial[..., 1:3] = lab[..., 1:3] * mid[..., None]
        good = _in_gamut(trial)
        lo = np.where(good, mid, lo)
        hi = np.where(good, hi, mid)

    out = lab.copy()
    out[..., 1:3] = lab[..., 1:3] * np.where(ok, 1.0, lo)[..., None]
    return out


def lightness(rgb) -> float:
    return float(rgb_to_oklab(np.array([rgb], dtype=np.float64))[0, 0])


def chroma(lab: np.ndarray) -> np.ndarray:
    return np.hypot(lab[..., 1], lab[..., 2])


def map_lightness(
    light: np.ndarray,
    anchor: float,
    target: float,
    floor: float = 0.0,
    gain: float = 1.0,
    shadow: float = 0.7,
) -> np.ndarray:
    """Two-segment lightness curve pinned so `anchor` lands exactly on `target`.

    Below the anchor it runs from `floor` up to the target, above it from the
    target up to a ceiling set by `gain`. Being monotonic it can never invert a
    gradient, and the anchor is hit exactly rather than approximately.

    `shadow` bends the lower segment. A dark target leaves little room beneath
    it, so a straight line there would squash several distinct vanilla shades
    into the same near-black and throw away the shading. Values under 1 lift the
    mid-shadows and keep those steps apart; 1.0 is the plain straight line.
    """
    light = np.asarray(light, dtype=np.float64)
    anchor = float(np.clip(anchor, 1e-6, 1.0 - 1e-6))
    ceil = min(1.0, target + (1.0 - anchor) * gain)

    ratio = np.clip(light / anchor, 0.0, 1.0)
    below = floor + (ratio ** max(shadow, 1e-6)) * (target - floor)
    above = target + ((light - anchor) / (1.0 - anchor)) * (ceil - target)
    return np.clip(np.where(light <= anchor, below, above), 0.0, 1.0)
