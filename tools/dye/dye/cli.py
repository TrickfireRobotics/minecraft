"""dye command line."""

from __future__ import annotations

import argparse
import sys
from pathlib import Path

from . import vanilla
from .algos import ALGORITHMS, Settings, describe_swap, dominant_colour
from .color import parse_hex, to_hex
from .io import iter_pngs, load, preview, save

RESET, DIM, BOLD = "\033[0m", "\033[2m", "\033[1m"
GREEN, YELLOW, RED, BLUE = "\033[32m", "\033[33m", "\033[31m", "\033[34m"
_TTY = sys.stdout.isatty()


def _c(text, code):
    return f"{code}{text}{RESET}" if _TTY else text


def ok(m):
    print(f"{_c(' ✓', GREEN)} {m}")


def warn(m):
    print(f"{_c(' !', YELLOW)} {m}")


def info(m):
    print(f"{_c('::', BLUE)} {m}")


def die(m, code=1):
    print(f"{_c(' ✗', RED)} {m}", file=sys.stderr)
    raise SystemExit(code)


def swatch(hex_colour: str) -> str:
    if not _TTY:
        return hex_colour
    r, g, b = parse_hex(hex_colour)
    return f"\033[48;2;{r};{g};{b}m  {RESET} {hex_colour}"


def settings_from(args) -> Settings:
    try:
        parse_hex(args.target)
        if getattr(args, "anchor", None):
            parse_hex(args.anchor)
    except ValueError as e:
        die(str(e))
    return Settings(
        target=args.target,
        anchor=getattr(args, "anchor", None),
        floor=args.floor,
        gain=args.gain,
        shadow=args.shadow,
        chroma_keep=args.chroma,
        chroma_pivot=args.pivot,
        chroma_falloff=args.falloff,
        tolerance=getattr(args, "tolerance", 0),
        smooth=args.smooth,
        keep_black=not getattr(args, "recolor_black", False),
        multiply=getattr(args, "multiply", False),
    )


def _destination(path: Path, args, roots: list[Path]) -> Path:
    if args.in_place:
        return path
    out = Path(args.output)
    for root in roots:
        try:
            return out / path.resolve().relative_to(root)
        except ValueError:
            continue
    return out / path.name


def run_algorithm(name: str, args) -> None:
    settings = settings_from(args)
    files = iter_pngs(args.paths)
    if not files:
        die("no png files matched")
    if not args.in_place and Path(args.output).resolve() in (p.resolve() for p in files):
        die("output path collides with an input file")

    roots = [Path(p).resolve() for p in args.paths if Path(p).is_dir()]
    algo = ALGORITHMS[name]

    info(f"{name} -> {args.target}" + (f", anchor {args.anchor}" if args.anchor else ""))
    if args.in_place:
        warn("writing in place")

    changed = skipped = 0
    for path in files:
        try:
            src = load(path)
        except Exception as e:  # noqa: BLE001 - a bad png just sits out
            warn(f"{path}: {e}")
            continue
        out = algo(src, settings)
        if out.shape == src.shape and (out == src).all():
            skipped += 1
            if not args.quiet and len(files) == 1:
                warn("nothing matched, the texture is unchanged")
            continue
        save(_destination(path, args, roots), out)
        changed += 1
        if args.verbose:
            print(f"   {path}")

    ok(f"{changed} texture(s) written" + (f", {skipped} unchanged" if skipped else ""))
    if not args.in_place and changed:
        print(f"   {_c(args.output + '/', DIM)}")


def cmd_tint(args):
    run_algorithm("tint", args)


def cmd_swap(args):
    run_algorithm("swap", args)


def cmd_palette(args):
    settings = settings_from(args)
    info("vanilla GUI greys, measured from the 1.21.1 client jar")
    print(f"   target {swatch(args.target)}\n")
    print(f"   {'from':<22}{'to':<22}{'share':>7}   role")
    total = 0.0
    for src, dst, share, role in describe_swap(settings):
        total += share
        print(f"   {swatch(src):<22}{swatch(dst):<22}{share:>6.2f}%   {role}")
    print()
    print(f"   {_c(f'{total:.1f}% of all vanilla GUI pixels are covered by these', DIM)}")
    kept = ", ".join(vanilla.KEEP_BY_DEFAULT)
    if settings.keep_black:
        print(f"   {_c(f'{kept} left alone, they are outlines not shades', DIM)}")


def cmd_inspect(args):
    for raw in args.paths:
        path = Path(raw)
        if not path.is_file():
            warn(f"{path} is not a file")
            continue
        rgba = load(path)
        dom = dominant_colour(rgba)
        opaque = rgba[rgba[..., 3] > 0]
        distinct = len({tuple(p) for p in opaque[:, :3].tolist()}) if opaque.size else 0
        print(f"{BOLD}{path}{RESET}" if _TTY else str(path))
        print(f"   size      {rgba.shape[1]}x{rgba.shape[0]}")
        print(f"   colours   {distinct} distinct")
        if dom:
            share = 100 * (opaque[:, :3] == dom).all(axis=-1).sum() / max(len(opaque), 1)
            print(f"   dominant  {swatch(to_hex(dom))}  {share:.1f}% of visible pixels")
            print(f"   {_c('tint uses this as the anchor unless you pass --anchor', DIM)}")


def cmd_preview(args):
    settings = settings_from(args)
    files = iter_pngs(args.paths)
    if not files:
        die("no png files matched")

    variants: list[tuple[str, Settings]] = []
    if args.sweep:
        for gain in (0.7, 1.0, 1.5):
            variants.append((f"tint gain={gain}", Settings(**{**vars(settings), "gain": gain})))
        variants.append(("tint multiply", Settings(**{**vars(settings), "multiply": True})))
        variants.append(("swap", settings))
    else:
        variants = [("tint", settings), ("swap", settings)]

    out_dir = Path(args.output)
    for path in files[: args.limit]:
        sheet = preview(path, settings, variants, scale=args.scale)
        dest = out_dir / f"{path.stem}-preview.png"
        dest.parent.mkdir(parents=True, exist_ok=True)
        sheet.save(dest)
        ok(str(dest))


def _common(p, *, with_anchor=True):
    p.add_argument("-t", "--target", default="#222431", help="the colour to move onto")
    if with_anchor:
        p.add_argument(
            "-a",
            "--anchor",
            help="source colour that should land exactly on the target "
            "(tint defaults to the texture's own dominant colour, swap to #c6c6c6)",
        )
    p.add_argument(
        "--smooth",
        type=float,
        default=0.0,
        help="merge colours within this rgb distance first, flattening vanilla's dither",
    )
    p.add_argument("--floor", type=float, default=0.0, help="lightness black maps to")
    p.add_argument("--gain", type=float, default=1.0, help="how far highlights rise")
    p.add_argument(
        "--shadow",
        type=float,
        default=0.7,
        help="bend of the shadow curve; under 1 keeps dark shades apart, 1.0 is linear",
    )
    p.add_argument("--chroma", type=float, default=0.85, help="how much own colour survives")
    p.add_argument(
        "--pivot", type=float, default=0.035, help="chroma at which a pixel counts as coloured"
    )
    p.add_argument(
        "--falloff",
        type=float,
        default=1.0,
        help="how fast colour fades as it darkens; 0 keeps it all",
    )


def _outputs(p):
    p.add_argument("paths", nargs="+", help="files, directories or globs")
    p.add_argument("-o", "--output", default="dye-out", help="output directory")
    p.add_argument("-i", "--in-place", action="store_true", help="overwrite the inputs")
    p.add_argument("-v", "--verbose", action="store_true")
    p.add_argument("-q", "--quiet", action="store_true")


def main(argv=None):
    p = argparse.ArgumentParser(
        prog="dye",
        description="Turn Minecraft GUI textures dark, keeping their shading and detail",
    )
    sub = p.add_subparsers(dest="cmd", required=True)

    s = sub.add_parser(
        "tint",
        help="move the whole texture onto the target colour, keeping shading",
        description="Every pixel moves. The anchor colour lands exactly on the target, "
        "lighter pixels stay lighter, darker stay darker, and coloured elements keep "
        "their hue so a shaded yellow button becomes a shaded dark yellow.",
    )
    _outputs(s)
    _common(s)
    s.add_argument(
        "--multiply",
        action="store_true",
        help="plain source x target instead of the perceptual curve",
    )
    s.set_defaults(func=cmd_tint)

    s = sub.add_parser(
        "swap",
        help="replace only the vanilla greys, leave every other colour alone",
        description="Only pixels matching the measured vanilla GUI palette change. "
        "Their replacements are derived from the target with the same lightness curve, "
        "so they shade consistently instead of being separate guesses.",
    )
    _outputs(s)
    _common(s)
    s.add_argument(
        "--tolerance", type=int, default=0, help="also catch near matches within this rgb distance"
    )
    s.add_argument("--recolor-black", action="store_true", help="recolour outlines too")
    s.set_defaults(func=cmd_swap)

    s = sub.add_parser("palette", help="show the vanilla greys and what swap turns them into")
    _common(s)
    s.add_argument("--recolor-black", action="store_true")
    s.set_defaults(func=cmd_palette)

    s = sub.add_parser("inspect", help="size, colour count and dominant colour of a texture")
    s.add_argument("paths", nargs="+")
    s.set_defaults(func=cmd_inspect)

    s = sub.add_parser("preview", help="before/after comparison image")
    s.add_argument("paths", nargs="+")
    s.add_argument("-o", "--output", default="dye-preview")
    s.add_argument("--scale", type=int, default=4)
    s.add_argument("--limit", type=int, default=12)
    s.add_argument("--sweep", action="store_true", help="compare several settings at once")
    _common(s)
    s.set_defaults(func=cmd_preview)

    args = p.parse_args(argv)
    try:
        args.func(args)
    except KeyboardInterrupt:
        print()
        raise SystemExit(130) from None
    return 0


if __name__ == "__main__":
    sys.exit(main())
