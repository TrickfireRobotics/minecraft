#!/usr/bin/env bash
set -euo pipefail

# Builds the pack's own NeoForge mods from custom-mods/ and drops the jars into
# overrides/, same idea as build-datapacks.sh. Run this after touching any Java
# source, then commit both the source and the jar.
#
# Each entry is <mod>:<overrides dir>, where <mod> is both the directory under
# custom-mods/ and the jar name. Client-only mods go to client/mods; anything
# the server needs too goes to shared/mods, the only mods directory that
# reaches both the .mrpack and a server built by azalea.

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

MODS=(
	"tfc-panorama:client/mods"
	"tfc-sortbridge:client/mods"
	"tfc-packcheck:shared/mods"
	"tfc-armorhide:shared/mods"
	"tfc-pickguard:shared/mods"
	"tfc-spawnguard:shared/mods"
	"tfc-asphalt:shared/mods"
	"tfc-foliage:server/mods"
	"tfc-playtime:server/mods"
)

for ENTRY in "${MODS[@]}"; do
	NAME="${ENTRY%%:*}"
	DEST="${ENTRY##*:}"
	SRC="$ROOT/custom-mods/$NAME"
	JAR_DEST="$ROOT/overrides/$DEST"

	(cd "$SRC" && ./gradlew --quiet build)

	BUILT=$(find "$SRC/build/libs" -name "$NAME-*.jar" ! -name "*-sources.jar" | head -n 1)
	if [[ -z "$BUILT" ]]; then
		echo "==> No jar built for $NAME" >&2
		exit 1
	fi

	mkdir -p "$JAR_DEST"
	cp "$BUILT" "$JAR_DEST/$NAME.jar"
	echo "==> Built $NAME.jar -> overrides/$DEST/"
done
