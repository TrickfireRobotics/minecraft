#!/usr/bin/env bash
set -euo pipefail

# Rebuilds the sixteen block textures from the Diesel Generators asphalt one, so
# a change on their side can be followed without redrawing anything. Needs the
# `dye` tool from tools/dye on PATH, which ./pipx-install-tools.sh puts there.
#
#   ./tint-textures.sh ~/.local/share/PrismLauncher/instances/<instance>/minecraft/mods/createdieselgenerators-*.jar
#
# Each target is a vanilla dye colour at 80% of its Oklab lightness, with chroma
# pulled back only as far as sRGB needs, which is what keeps the family darker
# than concrete and still clearly coloured. The anchor is the texture's own
# dominant grey, so the grain survives: every pixel keeps its distance from it.

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DEST="$ROOT/src/main/resources/assets/tfc_asphalt/textures/block"

TARGETS=(
	"white:#b8bebd"
	"orange:#be5a00"
	"magenta:#9d2295"
	"light_blue:#0086a9"
	"yellow:#c09f00"
	"lime:#5a9400"
	"pink:#bf5d7c"
	"gray:#31393b"
	"light_gray:#73736e"
	"cyan:#007474"
	"purple:#6b0097"
	"blue:#28288d"
	"brown:#653916"
	"green:#425b00"
	"red:#8d0002"
	"black:#121216"
)

if [[ $# -ne 1 ]]; then
	echo "usage: $(basename "$0") <createdieselgenerators jar>" >&2
	exit 2
fi

JAR="$1"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

unzip -q -o -j "$JAR" "assets/createdieselgenerators/textures/block/asphalt.png" -d "$TMP"
mkdir -p "$DEST"

for ENTRY in "${TARGETS[@]}"; do
	NAME="${ENTRY%%:*}"
	HEX="${ENTRY##*:}"
	dye tint "$TMP/asphalt.png" --target "$HEX" --shadow 1.0 --chroma 1.0 -o "$TMP/$NAME" --quiet
	mv "$TMP/$NAME/asphalt.png" "$DEST/${NAME}_asphalt.png"
	echo "==> ${NAME}_asphalt.png  $HEX"
done
