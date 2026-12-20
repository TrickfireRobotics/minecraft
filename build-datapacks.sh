#!/usr/bin/env bash
set -euo pipefail

# Packs each datapack source under overrides/server/datapacks/ into a loader jar
# in overrides/client/mods/, so clients get it in singleplayer. The dedicated
# server does not need the jar: its post-build hook zips the same source into
# world/datapacks/ on every `azalea server update`, which outranks mod datapacks.
#
# The source tree is the single point of truth. Edit the JSON there, run this,
# commit both.

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SRC_DIR="$ROOT/overrides/server/datapacks"
JAR_DEST="$ROOT/overrides/client/mods"

mkdir -p "$JAR_DEST"

for PACK in "$SRC_DIR"/*/; do
	[[ -d "$PACK" ]] || continue
	NAME="$(basename "$PACK")"
	JAR="$JAR_DEST/$NAME.jar"
	rm -f "$JAR"
	(cd "$PACK" && zip -q -r -X "$JAR" . -x '.*')
	echo "==> Built $NAME.jar"
done
