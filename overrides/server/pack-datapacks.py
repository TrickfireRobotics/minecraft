#!/usr/bin/env python3
"""Zip each datapack source directory into a world datapacks folder.

Called by post-build.sh after azalea copies the overrides in, so every
`azalea server update` reinstalls the pack's datapacks without needing zip(1)
on the host. Usage: pack-datapacks.py <src_dir> <dest_dir>

Entries are written sorted, with a fixed timestamp and a fixed mode, so an
unchanged source produces a byte-identical zip. The destination is only
replaced when the content actually differs, which keeps the file's mtime
stable and makes "did this update change anything" answerable from the logs.
"""

import hashlib
import os
import sys
import zipfile
from pathlib import Path

FIXED_DATE = (1980, 1, 1, 0, 0, 0)


def build_zip(src: Path, dest: Path) -> str:
    files = sorted(p for p in src.rglob("*") if p.is_file())
    if not files:
        return "empty"

    tmp = dest.with_suffix(dest.suffix + ".tmp")
    with zipfile.ZipFile(tmp, "w", zipfile.ZIP_DEFLATED) as z:
        for f in files:
            info = zipfile.ZipInfo(f.relative_to(src).as_posix(), FIXED_DATE)
            info.compress_type = zipfile.ZIP_DEFLATED
            info.external_attr = 0o100644 << 16
            z.writestr(info, f.read_bytes())

    new = hashlib.sha256(tmp.read_bytes()).hexdigest()
    old = hashlib.sha256(dest.read_bytes()).hexdigest() if dest.exists() else None
    if new == old:
        tmp.unlink()
        return "unchanged"

    os.replace(tmp, dest)
    return "written"


def main() -> int:
    if len(sys.argv) != 3:
        print(f"usage: {sys.argv[0]} <src_dir> <dest_dir>", file=sys.stderr)
        return 2

    src_dir, dest_dir = Path(sys.argv[1]), Path(sys.argv[2])
    if not src_dir.is_dir():
        print(f"==> No datapack sources at {src_dir}")
        return 0

    dest_dir.mkdir(parents=True, exist_ok=True)
    failed = False

    for pack in sorted(p for p in src_dir.iterdir() if p.is_dir()):
        dest = dest_dir / f"{pack.name}.zip"
        try:
            status = build_zip(pack, dest)
        except OSError as e:
            print(f"==> WARNING: {pack.name}: {e}", file=sys.stderr)
            failed = True
            continue

        if status == "empty":
            print(f"==> WARNING: {pack.name} has no files, skipped", file=sys.stderr)
            failed = True
        else:
            print(f"==> Datapack {pack.name}.zip ({status})")

    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
