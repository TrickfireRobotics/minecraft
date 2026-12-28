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

# How many seconds the server waits on a silent connection before dropping it as
# "Timed out". NeoForge reads this from a system property in a static initialiser,
# so it has to be a JVM flag, and the NeoForge installer rewrites user_jvm_args.txt
# on every loader bump, hence re-applying it here.
#
# Vanilla is 30, which a client cannot always meet while it is chewing through the
# join burst on a pack this size. Packet Fixer's own `timeout` setting does not
# cover this on NeoForge: it only patches the literal 30 in Connection$1, which is
# the client-side outbound path, and its NeoForge build ships no
# ServerConnectionListener mixin. Raising this is the only thing that moves it.
#
# The cost of a larger value is that a player whose connection really died keeps
# their slot, and their body, in the world for that long.
READ_TIMEOUT=60
JVM_ARGS="$ROOT_DIR/user_jvm_args.txt"

if [[ -f "$JVM_ARGS" ]]; then
	if grep -q -- "-Dneoforge.readTimeout=" "$JVM_ARGS"; then
		sed -i -E "s/-Dneoforge\.readTimeout=[0-9]+/-Dneoforge.readTimeout=$READ_TIMEOUT/" "$JVM_ARGS"
		echo "==> Set read timeout to ${READ_TIMEOUT}s"
	else
		printf '\n-Dneoforge.readTimeout=%s\n' "$READ_TIMEOUT" >>"$JVM_ARGS"
		echo "==> Added read timeout of ${READ_TIMEOUT}s"
	fi
else
	echo "==> WARNING: no user_jvm_args.txt, read timeout left at the default 30s" >&2
fi
