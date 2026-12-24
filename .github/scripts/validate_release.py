#!/usr/bin/env python3

"""
Validate that the pushed git tag matches azalea.json

Expected tag formats:
    vX.Y.Z+MC
    vX.Y.Z+MC.X

Examples:
    v1.2.3+1.21
    v1.2.3+1.21.1
"""

from __future__ import annotations
import json
import os
import re
import sys
from pathlib import Path


TAG = os.getenv("RELEASE_TAG") or os.getenv("GITHUB_REF_NAME")

if not TAG:
    print("[ERROR] RELEASE_TAG or GITHUB_REF_NAME not set.")
    sys.exit(1)

print(f"[INFO] Validating tag: {TAG}")

# -----------------------------
# Validate tag format
# -----------------------------

pattern = r"^v(\d+\.\d+\.\d+)\+(\d+\.\d+(?:\.\d+)?)$"
match = re.match(pattern, TAG)

if not match:
    print("[ERROR] Invalid tag format. Expected: vX.Y.Z+MC or vX.Y.Z+MC.X")
    sys.exit(1)

tag_version = match.group(1)
tag_mc = match.group(2)

print(f"[INFO] Tag version: {tag_version}")
print(f"[INFO] Tag MC: {tag_mc}")

# -----------------------------
# Load azalea.json
# -----------------------------

config_path = Path("azalea.json")

if not config_path.exists():
    print("[ERROR] azalea.json not found in repo root.")
    sys.exit(1)

with config_path.open() as f:
    data = json.load(f)

pack_name = data.get("name") or "modpack"
json_version = (data.get("version") or "").lstrip("v")
json_mc = data.get("minecraft_version")
loader = data.get("loader")
loader_version = data.get("loader_version")

print(f"[INFO] JSON version: {json_version}")
print(f"[INFO] JSON MC: {json_mc}")
print(f"[INFO] JSON loader: {loader} {loader_version}")

# -----------------------------
# Compare versions
# -----------------------------

failed = False

if json_version != tag_version:
    print("[ERROR] Version mismatch!")
    print(f"   Tag:  {tag_version}")
    print(f"   JSON: {json_version}")
    failed = True

if json_mc != tag_mc:
    print("[ERROR] Minecraft version mismatch!")
    print(f"   Tag MC:  {tag_mc}")
    print(f"   JSON MC: {json_mc}")
    failed = True

if not loader:
    print("[ERROR] No loader set in azalea.json.")
    failed = True

# -----------------------------
# Compare the stamped pack version
# -----------------------------

# tfc-packcheck reads this at runtime to gate joins and to spot pack updates, and
# release.sh writes it. A stale one locks the wrong people out, so it fails here.

packcheck_path = Path("overrides/shared/config/packcheck.toml")

if not packcheck_path.exists():
    print(f"[ERROR] {packcheck_path} not found. Run ./release.sh to stamp it.")
    failed = True
else:
    stamped = re.search(
        r'^\s*version\s*=\s*"([^"]*)"', packcheck_path.read_text(), re.MULTILINE
    )

    if not stamped:
        print(f"[ERROR] No version in {packcheck_path}.")
        failed = True
    elif stamped.group(1) != tag_version:
        print("[ERROR] Stamped pack version mismatch!")
        print(f"   Tag:       {tag_version}")
        print(f"   packcheck: {stamped.group(1)}")
        failed = True

if failed:
    sys.exit(1)

print("[SUCCESS] Version validation passed")

# -----------------------------
# Export outputs for Actions
# -----------------------------

# modrinth loader slugs are lowercase, display names are not
LOADER_DISPLAY = {
    "neoforge": "NeoForge",
    "forge": "Forge",
    "fabric": "Fabric",
    "quilt": "Quilt",
}

output_file = os.getenv("GITHUB_OUTPUT")
if output_file:
    with open(output_file, "a") as f:
        f.write(f"name={pack_name}\n")
        f.write(f"version={tag_version}\n")
        f.write(f"minecraft={tag_mc}\n")
        f.write(f"loader={loader}\n")
        f.write(f"loader_display={LOADER_DISPLAY.get(loader, loader.title())}\n")
        f.write(f"loader_version={loader_version}\n")

print("[INFO] Done")
