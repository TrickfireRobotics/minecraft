"""The vanilla GUI palette, measured rather than guessed.

Shares come from every assets/minecraft/textures/gui png in the 1.21.1 client
jar (463 textures, 1.49M opaque pixels). These 17 greys are 64% of all of them,
and the top two alone are 44%, which is why swapping just those two already
reads as a different theme.
"""

from __future__ import annotations

# hex -> (share of all opaque GUI pixels, what the colour is used for)
GREYS: dict[str, tuple[float, str]] = {
    "#c6c6c6": (22.86, "panel background"),
    "#8b8b8b": (21.63, "slot background, inset fill"),
    "#ffffff": (4.57, "top-left bevel highlight"),
    "#373737": (4.32, "slot inner shadow"),
    "#000000": (4.10, "borders, text shadow"),
    "#212121": (2.59, "dark fill, tooltip body"),
    "#555555": (2.00, "bottom-right bevel shadow"),
    "#dedede": (0.55, "light bevel, scrollbar"),
    "#2c2c2c": (0.41, "dark inset"),
    "#303030": (0.34, "dark inset"),
    "#020202": (0.16, "near-black border"),
    "#4a4a4a": (0.14, "mid shadow"),
    "#aaaaaa": (0.12, "mid highlight"),
    "#2a2a2a": (0.12, "dark inset"),
    "#6f6f6f": (0.12, "mid tone"),
    "#494949": (0.11, "mid shadow"),
    "#757575": (0.10, "mid tone"),
}

# The one the panel background maps to. Everything else is derived relative to it.
ANCHOR = "#c6c6c6"

# Pure black is a border, not a shade. Recolouring it makes outlines muddy and
# costs the artwork its definition, so leave it alone unless asked.
KEEP_BY_DEFAULT = ("#000000", "#020202")


def palette(minimum_share: float = 0.0, keep_black: bool = True) -> list[str]:
    """Vanilla greys worth replacing, most common first."""
    out = [h for h, (share, _) in GREYS.items() if share >= minimum_share]
    if keep_black:
        out = [h for h in out if h not in KEEP_BY_DEFAULT]
    return sorted(out, key=lambda h: -GREYS[h][0])


def describe(hex_colour: str) -> str:
    entry = GREYS.get(hex_colour.lower())
    return entry[1] if entry else ""
