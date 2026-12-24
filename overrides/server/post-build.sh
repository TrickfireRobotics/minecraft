#!/bin/bash

ROOT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]:-$0}")" &>/dev/null && pwd 2>/dev/null)"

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

if [[ -d "$ROOT_DIR/datapacks" ]]; then
	python3 "$ROOT_DIR/pack-datapacks.py" "$ROOT_DIR/datapacks" "$ROOT_DIR/world/datapacks" ||
		echo "==> WARNING: datapack packing failed" >&2
fi
