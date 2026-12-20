#!/bin/bash

# Strips mods that azalea resolves as server-side but that only load on a
# client. Azalea goes by Modrinth's client_side/server_side fields, and these
# are tagged wrong upstream, so they come back on every `azalea server update`.

ROOT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]:-$0}")" &>/dev/null && pwd 2>/dev/null)"

# toadlib claims server_side=required on Modrinth, but its config classes are
# annotated client-dist and FML kills the server when it constructs them.
# palladium is marked client_side=required/server_side=optional and depends on
# toadlib, so it has to go with it.
# the -Xlog:gc* JVM flag cannot create its own directory, so a fresh build dies
# at startup with "Error opening log file 'logs/gc.log'" unless this exists
mkdir -p "$ROOT_DIR/logs"

CLIENT_ONLY=(
	"Palladium"
	"Toadlib"
)

for PATTERN in "${CLIENT_ONLY[@]}"; do
	MATCHES=$(find "$ROOT_DIR/mods" -maxdepth 1 -iname "*${PATTERN}*.jar" 2>/dev/null)

	if [[ -z "$MATCHES" ]]; then
		echo "==> $PATTERN: nothing to remove"
		continue
	fi

	while IFS= read -r JAR; do
		rm -f "$JAR" && echo "==> Removed $(basename "$JAR")"
	done <<<"$MATCHES"
done

# Zips each datapack source azalea just copied in into world/datapacks/. World
# datapacks outrank mod datapacks, which is the only way to reliably win against
# Still Life's overrides of minecraft:oak and minecraft:fancy_oak. Mod load order
# is dependency-sorted, so a jar in mods/ is not a guarantee.
# python3 does the zipping because tfserver has no zip or unzip installed.

if [[ -d "$ROOT_DIR/datapacks" ]]; then
	python3 "$ROOT_DIR/pack-datapacks.py" "$ROOT_DIR/datapacks" "$ROOT_DIR/world/datapacks" ||
		echo "==> WARNING: datapack packing failed" >&2
fi
