"""uipack command line."""

from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

from . import build, config, extract, sources
from .manifest import REDRAWN, Manifest
from .util import bold, die, dim, ok, warn

INIT_CONFIG = """# uipack - pull mod GUI textures out for redrawing, then pack them up
[pack]
name = "{name}"
description = "{description}"
mc_version = "{mc_version}"
# where the textures live for hand redrawing, relative to the pack root
textures = "{textures}"
# where the built zip is written; keep it out of git and let export place it
output = "{output}"

[sources]
# dirs of azalea-style <slug>.json metadata, relative to the pack root
mod_dirs = ["mods"]
# dirs of jars to read directly, e.g. a Prism instance's mods folder
jar_dirs = []
cache = ".uipack/jars"
# pull vanilla's own GUI textures in too, so the pack can stand alone
vanilla = true

[extract]
# add paths here when a mod hides its GUI art somewhere unusual
include = [
{include}
]
exclude = [
{exclude}
]
"""


def _fmt_list(items):
    return "\n".join(f'    "{i}",' for i in items)


def cmd_init(args):
    work = Path(args.dir).resolve()
    cfg_path = work / config.CONFIG_NAME
    if cfg_path.exists() and not args.force:
        die(f"{cfg_path} already exists, pass --force to overwrite")
    root = work.parent if work.name == "uipack" else work

    mc_version, name, description = args.mc_version, args.name, args.description
    pack_json = root / "azalea.json"
    if pack_json.is_file():
        try:
            data = json.loads(pack_json.read_text())
            mc_version = mc_version or data.get("minecraft_version")
            name = name or f"{data.get('name', 'pack')}-ui"
            description = description or f"{data.get('name', 'pack')} UI"
            ok(f"picked up {dim('azalea.json')}: {name}, mc {mc_version}")
        except ValueError:
            pass

    work.mkdir(parents=True, exist_ok=True)
    cfg_path.write_text(
        INIT_CONFIG.format(
            name=name or "ui-pack",
            description=description or "UI resourcepack",
            mc_version=mc_version or "1.21.1",
            textures=args.textures,
            output=args.output,
            include=_fmt_list(config.DEFAULT_INCLUDE),
            exclude=_fmt_list(config.DEFAULT_EXCLUDE),
        ),
        encoding="utf-8",
    )
    ok(f"wrote {cfg_path}")
    print(f"   next: {bold('uipack pull')}")


def _load(args) -> config.Config:
    return config.load(Path(args.config).resolve() if args.config else None)


def cmd_pull(args):
    cfg = _load(args)
    manifest = Manifest.load(cfg.manifest_path)
    jars = sources.resolve(cfg, only=args.mod, offline=args.offline)
    if not jars:
        die("no jars resolved; check [sources] in uipack.toml")
    result = extract.run(cfg, jars, manifest, refresh=args.refresh, verbose=args.verbose)
    manifest.save()
    extract.report(cfg, result, manifest)


def cmd_status(args):
    cfg = _load(args)
    build.status(cfg, Manifest.load(cfg.manifest_path), per_mod=args.per_mod)


def cmd_stale(args):
    cfg = _load(args)
    manifest = Manifest.load(cfg.manifest_path)
    stale = manifest.stale(cfg.textures_dir)
    if not stale:
        ok("every redrawn texture matches its current mod version")
        return
    warn(f"{len(stale)} redrawn texture(s) changed upstream:")
    for key in stale:
        print(f"   {manifest.textures[key].mod:<24} {key}")
    raise SystemExit(1)


def cmd_list(args):
    cfg = _load(args)
    manifest = Manifest.load(cfg.manifest_path)
    src = cfg.textures_dir
    groups: dict[str, list[str]] = {}
    for p in sorted(src.rglob("*.png")):
        key = str(p.relative_to(src))
        entry = manifest.textures.get(key)
        groups.setdefault(entry.mod if entry else key.split("/")[0], []).append(key)
    for mod in sorted(groups):
        if args.mod and mod not in args.mod:
            continue
        if args.todo and all(manifest.classify(k, src) == REDRAWN for k in groups[mod]):
            continue
        print(bold(mod))
        for key in groups[mod]:
            done = manifest.classify(key, src) == REDRAWN
            if args.todo and done:
                continue
            entry = manifest.textures.get(key)
            size = f"{entry.width}x{entry.height}" if entry else "?"
            print(f" {'*' if done else ' '} {key:<66} {dim(size)}")


def cmd_sheet(args):
    cfg = _load(args)
    manifest = Manifest.load(cfg.manifest_path)
    src = cfg.textures_dir
    mods = args.mod or sorted(
        {
            (manifest.textures[k].mod if k in manifest.textures else k.split("/")[0])
            for k in (str(p.relative_to(src)) for p in src.rglob("*.png"))
        }
    )
    for mod in mods:
        ok(str(build.contact_sheet(cfg, manifest, mod, cell=args.cell).relative_to(cfg.root)))


def cmd_build(args):
    cfg = _load(args)
    manifest = Manifest.load(cfg.manifest_path)
    result = build.zip_pack(
        cfg,
        manifest,
        out_path=Path(args.output).resolve() if args.output else None,
        everything=args.all,
    )
    if not result.textures:
        warn("nothing redrawn yet, so the pack is empty")
        print(f"   {dim('pass --all to ship the untouched originals too')}")
    size = result.path.stat().st_size / 1024
    rel = result.path.relative_to(cfg.root) if cfg.root in result.path.parents else result.path
    ok(f"{rel} ({size:.0f} KiB, {result.textures} textures, {result.sidecars} sidecars)")
    if result.skipped_untouched and not args.all:
        print(f"   {dim(f'{result.skipped_untouched} untouched original(s) left out')}")


def main(argv=None):
    p = argparse.ArgumentParser(
        prog="uipack",
        description="Pull mod GUI textures out for redrawing, then pack them up",
    )
    p.add_argument("-c", "--config", help=f"path to {config.CONFIG_NAME}")
    sub = p.add_subparsers(dest="cmd", required=True)

    s = sub.add_parser("init", help="create uipack.toml")
    s.add_argument("dir", nargs="?", default="uipack")
    s.add_argument("--name")
    s.add_argument("--description")
    s.add_argument("--mc-version")
    s.add_argument("--textures", default="dark-textures")
    s.add_argument("--output", default="build/resourcepacks")
    s.add_argument("--force", action="store_true")
    s.set_defaults(func=cmd_init)

    s = sub.add_parser("pull", help="add any new GUI texture from the jars, never overwrite")
    s.add_argument("mod", nargs="*", help="limit to these mod slugs")
    s.add_argument("--offline", action="store_true", help="fail instead of downloading")
    s.add_argument(
        "--refresh",
        action="store_true",
        help="also update originals you have not redrawn yet to the current jar",
    )
    s.add_argument("-v", "--verbose", action="store_true")
    s.set_defaults(func=cmd_pull)

    s = sub.add_parser("build", help="zip the redrawn textures into a resourcepack")
    s.add_argument("-o", "--output")
    s.add_argument("--all", action="store_true", help="ship untouched originals too")
    s.set_defaults(func=cmd_build)

    s = sub.add_parser("status", help="how much is redrawn")
    s.add_argument("--per-mod", action="store_true")
    s.set_defaults(func=cmd_status)

    s = sub.add_parser("stale", help="redrawn textures whose mod changed underneath them")
    s.set_defaults(func=cmd_stale)

    s = sub.add_parser("list", help="every texture, * marks redrawn")
    s.add_argument("mod", nargs="*")
    s.add_argument("--todo", action="store_true", help="only what is still untouched")
    s.set_defaults(func=cmd_list)

    s = sub.add_parser("sheet", help="contact sheet per mod")
    s.add_argument("mod", nargs="*")
    s.add_argument("--cell", type=int, default=96)
    s.set_defaults(func=cmd_sheet)

    args = p.parse_args(argv)
    try:
        args.func(args)
    except KeyboardInterrupt:
        print()
        raise SystemExit(130) from None
    return 0


if __name__ == "__main__":
    sys.exit(main())
