#!/usr/bin/env python3
"""Turns a worldgen mod's biome definitions into tfc-foliage presets.

Reads every biome in the given jar(s), pulls the vegetal decoration step, and
records how often each feature is expected to land per chunk, keeping the noise
field that governs where it clumps rather than averaging it away. The mod
paints a WorldEdit selection column by column, so it needs a per-column chance,
and reading the same noise is what gives it the mod's groves and clearings
instead of an even carpet.

Usage: ./gen-presets.py <jar> [<jar>...] -o src/main/resources/.../presets.json
"""

from __future__ import annotations

import argparse
import json
import re
import sys
import zipfile
from pathlib import Path

# biome feature steps, in the order Minecraft runs them. index 9 is the one
# that carries trees, ground cover and surface patches
VEGETAL_DECORATION = 9

BLOCKS_PER_CHUNK = 256

# noise samples used to integrate noise_based_count. Minecraft's BIOME_INFO_NOISE
# is a single perlin octave; a uniform spread over [-1, 1] is a rough stand-in
# that keeps negative offsets from collapsing to zero
NOISE_SAMPLES = 2001

# how deep to follow nested selectors before giving up and painting the group
MAX_SELECTOR_DEPTH = 4


TRAILING_COMMA = re.compile(rb",(\s*[\]}])")


def loads_lenient(raw: bytes) -> dict:
    """Minecraft's parser allows trailing commas and some mod data relies on it."""
    try:
        return json.loads(raw)
    except json.JSONDecodeError:
        return json.loads(TRAILING_COMMA.sub(rb"\1", raw))


def jar_data(jars: list[Path]) -> dict[str, dict]:
    """Maps data/<ns>/<registry>/<path>.json to parsed JSON, later jars winning."""
    out: dict[str, dict] = {}
    for jar in jars:
        with zipfile.ZipFile(jar) as zf:
            for name in zf.namelist():
                if not name.startswith("data/") or not name.endswith(".json"):
                    continue
                try:
                    out[name] = loads_lenient(zf.read(name))
                except json.JSONDecodeError as exc:
                    print(f"skipping unparseable {name}: {exc}", file=sys.stderr)
    return out


def path_for(resource_id: str, registry: str) -> str:
    ns, _, path = resource_id.partition(":")
    if not path:
        ns, path = "minecraft", ns
    return f"data/{ns}/worldgen/{registry}/{path}.json"


def int_provider_mean(value) -> float:
    """Mean of a Minecraft IntProvider, which may be a bare number."""
    if isinstance(value, (int, float)):
        return float(value)
    if not isinstance(value, dict):
        return 1.0
    kind = value.get("type", "minecraft:constant")
    cfg = value.get("value", value)
    if kind.endswith("constant"):
        return float(cfg if isinstance(cfg, (int, float)) else cfg.get("value", 1))
    if kind.endswith("uniform"):
        return (cfg["min_inclusive"] + cfg["max_inclusive"]) / 2
    if kind.endswith("biased_to_bottom"):
        # skewed low; the midpoint is close enough for a density estimate
        return (cfg["min_inclusive"] + cfg["max_inclusive"]) / 2
    if kind.endswith("clamped_normal"):
        return float(cfg.get("mean", 1))
    if kind.endswith("weighted_list"):
        entries = cfg.get("distribution", [])
        total = sum(e.get("weight", 1) for e in entries) or 1
        return sum(int_provider_mean(e["data"]) * e.get("weight", 1) for e in entries) / total
    return 1.0


def noise_based_count_mean(ratio: float, offset: float) -> float:
    """E[max(0, ceil((noise + offset) * ratio))] over the noise stand-in."""
    total = 0.0
    for i in range(NOISE_SAMPLES):
        noise = -1.0 + 2.0 * i / (NOISE_SAMPLES - 1)
        total += max(0, -(-((noise + offset) * ratio) // 1))
    return total / NOISE_SAMPLES


def placement_share(placement: list[dict]) -> tuple[float, dict | None] | None:
    """Attempts per chunk, split into a flat part and the noise that shapes it.

    The flat part is everything that scales the count the same everywhere. The
    noise part is kept whole, because Minecraft samples it per position and it
    drops to zero over large stretches, which is exactly what carves the gaps
    between groves. Averaging it would give a forest of uniform thickness.
    """
    share = 1.0
    noise = None
    for mod in placement:
        kind = mod.get("type", "")
        if kind.endswith(":count"):
            share *= int_provider_mean(mod.get("count", 1))
        elif kind.endswith(":rarity_filter"):
            share /= float(mod.get("chance", 1))
        elif kind.endswith(":noise_based_count"):
            params = {
                "ratio": float(mod["noise_to_count_ratio"]),
                "factor": float(mod.get("noise_factor", 1.0)),
                "offset": float(mod.get("noise_offset", 0.0)),
            }
            if noise is None:
                noise = params
            else:
                # a second field stacked on the first, flatten this one
                share *= noise_based_count_mean(params["ratio"], params["offset"])
        elif kind.endswith(":noise_threshold_count"):
            share *= (
                int_provider_mean(mod.get("below_noise", 1))
                + int_provider_mean(mod.get("above_noise", 1))
            ) / 2
        elif kind.endswith(":count_on_every_layer"):
            # cave decoration, one attempt per exposed layer. not something the
            # surface painter can reproduce
            return None
    return share, noise


def is_tree(feature_id: str, data: dict[str, dict], depth: int = 0) -> bool:
    """Whether a configured feature ends up planting an actual tree.

    Most of the mod's trees are wrapped in a patch or a selector, so this
    unwraps until it finds a minecraft:tree or runs out. The mod uses it to
    decide which layers get the minimum spacing rule, since crowding matters
    for trunks and not for grass.
    """
    if depth >= MAX_SELECTOR_DEPTH + 2:
        return False
    entry = data.get(path_for(feature_id, "configured_feature"))
    if entry is None:
        return False
    return _is_tree_node(entry, data, depth)


def _is_tree_node(node, data: dict[str, dict], depth: int) -> bool:
    if depth >= MAX_SELECTOR_DEPTH + 2 or not isinstance(node, dict):
        return False
    kind = node.get("type", "")
    if kind.endswith(":tree"):
        return True

    config = node.get("config", {})
    inner = []
    if kind.endswith((":random_patch", ":vegetation_patch", ":flower")):
        inner = [config.get("feature"), config.get("vegetation_feature")]
    elif kind.endswith(":simple_random_selector"):
        inner = list(config.get("features", []))
    elif kind.endswith(":random_selector"):
        inner = [config.get("default")] + [c.get("feature") for c in config.get("features", [])]

    for child in inner:
        if child is None:
            continue
        if isinstance(child, str):
            placed = data.get(path_for(child, "placed_feature"))
            target = placed.get("feature") if placed else child
            if isinstance(target, str) and is_tree(target, data, depth + 1):
                return True
        elif isinstance(child, dict):
            # an inline placed feature wraps its configured feature again
            node_or_feature = child.get("feature", child)
            if _is_tree_node(node_or_feature, data, depth + 1):
                return True
    return False


def rarity_of(placement: list[dict]) -> float:
    """Just the per-attempt probability gates from a chain."""
    share = 1.0
    for mod in placement:
        if mod.get("type", "").endswith(":rarity_filter"):
            share /= float(mod.get("chance", 1))
    return share


def resolve(placed_id: str, data: dict[str, dict]) -> dict | None:
    """Placed feature id -> one preset layer."""
    entry = data.get(path_for(placed_id, "placed_feature"))
    if entry is None:
        return None
    feature = entry.get("feature")
    if not isinstance(feature, str):
        # inline anonymous feature, nothing for WorldEdit to name
        return None

    placement = entry.get("placement", [])

    # placed by scanning for blocks an earlier pass left behind, such as a palm
    # crown searching upward for its trunk. there is no single surface to paint
    # that on, and placing it at ground level would just drop leaves on the dirt
    for mod in placement:
        if mod.get("type", "").endswith(":environment_scan"):
            return None

    result = placement_share(placement)
    if result is None:
        return None
    share, noise = result
    if share <= 0:
        return None

    layer = {"feature": feature, "share": share}
    if noise is not None:
        layer["noise"] = noise
    return layer


def tag_trees(layers: list[dict], data: dict[str, dict]) -> list[dict]:
    for layer in layers:
        if is_tree(layer["feature"], data):
            layer["tree"] = True
    return layers


def title_case(slug: str) -> str:
    return re.sub(r"[_/]", " ", slug).title()


def flatten(layer: dict, data: dict[str, dict], depth: int = 0) -> list[dict]:
    """Expands a random selector into one layer per species.

    A biome's tree group is a selector whose children are placed features, and
    those children carry their own count, noise_based_count and in_square. Left
    alone, painting the group once per column reruns that whole chunk-wide
    scatter from every column, which multiplies the tree count by around forty
    and throws trees onto neighbouring columns whose ground was never checked.

    Picking the species here instead means each chosen column gets exactly one
    tree, placed on the block the painter verified. A child's own rarity filter
    survives, since that is a straight probability, but its count and noise do
    not: those exist to scatter copies across a chunk, which is the job the
    painter is already doing.
    """
    feature_id = layer["feature"]
    entry = data.get(path_for(feature_id, "configured_feature"))
    if entry is None or depth >= MAX_SELECTOR_DEPTH:
        return [layer]

    kind = entry.get("type", "")
    config = entry.get("config", {})

    if kind.endswith(":random_selector"):
        children: list[tuple[str, float]] = []
        remaining = 1.0
        for child in config.get("features", []):
            chance = float(child.get("chance", 0.0))
            target = child.get("feature")
            if not isinstance(target, str):
                return [layer]
            children.append((target, remaining * chance))
            remaining *= 1.0 - chance
        default = config.get("default")
        if not isinstance(default, str):
            return [layer]
        children.append((default, remaining))
    elif kind.endswith(":simple_random_selector"):
        targets = config.get("features", [])
        if not targets or not all(isinstance(t, str) for t in targets):
            return [layer]
        children = [(t, 1.0 / len(targets)) for t in targets]
    else:
        return [layer]

    out: list[dict] = []
    for placed_id, pick in children:
        if pick <= 0:
            continue
        child = data.get(path_for(placed_id, "placed_feature"))
        if child is None or not isinstance(child.get("feature"), str):
            continue
        share = layer["share"] * pick * rarity_of(child.get("placement", []))
        if share <= 0:
            continue
        nested = dict(layer, feature=child["feature"], share=share)
        out.extend(flatten(nested, data, depth + 1))
    return out or [layer]


def merge(layers: list[dict]) -> list[dict]:
    """Sums repeats, keeping the order the biome generates them in."""
    out: list[dict] = []
    index: dict[str, int] = {}
    for layer in layers:
        key = layer["feature"] + json.dumps(layer.get("noise"), sort_keys=True)
        at = index.get(key)
        if at is None:
            index[key] = len(out)
            out.append(dict(layer))
        else:
            out[at]["share"] += layer["share"]
    for layer in out:
        layer["share"] = round(layer["share"], 6)
    return [layer for layer in out if layer["share"] > 0]


def build(data: dict[str, dict], namespace: str) -> dict:
    presets = {}
    skipped: dict[str, int] = {}
    prefix = f"data/{namespace}/worldgen/biome/"
    for key in sorted(data):
        if not key.startswith(prefix):
            continue
        biome_id = f"{namespace}:{key[len(prefix):-len('.json')]}"
        steps = data[key].get("features", [])
        if len(steps) <= VEGETAL_DECORATION:
            continue
        layers = []
        for placed_id in steps[VEGETAL_DECORATION]:
            layer = resolve(placed_id, data)
            if layer is None:
                skipped[placed_id] = skipped.get(placed_id, 0) + 1
            else:
                layers.extend(flatten(layer, data))
        # repeats collapse once placement is dropped, so fold them together
        layers = tag_trees(merge(layers), data)
        if not layers:
            continue
        slug = biome_id.split(":", 1)[1]
        presets[slug] = {
            "name": title_case(slug),
            "biome": biome_id,
            "layers": layers,
        }

    for placed_id, hits in sorted(skipped.items(), key=lambda kv: -kv[1]):
        print(f"unresolved: {placed_id} (in {hits} biomes)", file=sys.stderr)
    return {"presets": presets}


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("jars", nargs="+", type=Path)
    ap.add_argument("-o", "--out", type=Path, required=True)
    ap.add_argument("-n", "--namespace", default="still_life")
    args = ap.parse_args()

    data = jar_data(args.jars)
    result = build(data, args.namespace)
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(result, indent=2) + "\n")
    print(f"wrote {len(result['presets'])} presets to {args.out}", file=sys.stderr)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
