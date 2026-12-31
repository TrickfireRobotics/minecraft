#!/usr/bin/env bash
set -euo pipefail

# Packs the title screen panorama into a resource-only mod jar.
#
# A mod's assets are always on, with no entry in options.txt, which is the whole
# point: the pack can change the panorama without touching a file that also
# holds everyone's keybinds. They sit above vanilla and below every resource
# pack, so anyone who wants their own panorama still just enables a pack.
#
# Azalea runs this as a pre-export hook and export.include copies the jar from
# build/mods into the pack's mods/, so nothing generated is committed. The
# source zip is whatever /panorama wrote, dropped in panorama/ as it came.

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

SOURCE="$ROOT/panorama/tfc-panorama.zip"
OUT_DIR="$ROOT/build/mods"
JAR="$OUT_DIR/tfc-panorama-assets.jar"
VERSION="${AZALEA_PACK_VERSION:-0.0.0}"

if [[ ! -f "$SOURCE" ]]; then
	echo "==> No panorama at ${SOURCE#"$ROOT"/}" >&2
	exit 1
fi

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

# pack.mcmeta and pack.png describe a resource pack, and a mod jar is not one.
# NeoForge writes the mod resources their own metadata at the right pack format
unzip -q "$SOURCE" -d "$WORK" -x pack.mcmeta pack.png

if [[ ! -d "$WORK/assets" ]]; then
	echo "==> ${SOURCE#"$ROOT"/} has no assets/ in it" >&2
	exit 1
fi

mkdir -p "$WORK/META-INF"
cat >"$WORK/META-INF/neoforge.mods.toml" <<EOF
modLoader = "lowcodefml"
loaderVersion = "[4,)"
license = "MIT"
issueTrackerURL = "https://github.com/TrickfireRobotics/minecraft/issues"

[[mods]]
modId = "tfc_panorama_assets"
version = "$VERSION"
displayName = "Panorama Assets"
authors = "TrickFire Robotics"
description = '''The title screen panorama, as a mod so it needs no entry in options.txt. Any resource pack still overrides it.'''

[[dependencies.tfc_panorama_assets]]
modId = "minecraft"
type = "required"
versionRange = "[1.21.1,1.21.2)"
ordering = "NONE"
side = "CLIENT"
EOF

mkdir -p "$OUT_DIR"
rm -f "$JAR"
(cd "$WORK" && zip -q -r -X "$JAR" .)

echo "==> Built ${JAR#"$ROOT"/} ($(du -h "$JAR" | cut -f1))"
