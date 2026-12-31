#!/usr/bin/env bash
set -euo pipefail

# Pulls configs out of a Prism Launcher instance and sorts them into the three
# buckets the pack ships:
#
#   overrides/client/config/modpack_defaults/  player preferences. Config Manager
#                                             copies these in only when the file
#                                             is missing, so updating the pack
#                                             never wipes someone's settings.
#   overrides/shared/config/                  hard overrides. Rewritten on every
#                                             install and every server build, so
#                                             gameplay stays in sync.
#   overrides/server/config/                  server-only, never shipped to clients.
#
# Anything new lands in shared/ unless a CLIENT pattern below claims it, so a
# freshly added Create addon's -server.toml reaches the server by default.

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

DEFAULTS_DEST="$ROOT/overrides/client/config/modpack_defaults"
SHARED_DEST="$ROOT/overrides/shared/config"
SERVER_DEST="$ROOT/overrides/server/config"

# never shipped: machine-specific state, per-world leftovers, Config Manager's
# own scratch files, and the defaults tree itself (it lives in the instance too)
SKIP=(
	"modpack_defaults/*"
	"CONFIG_MANAGER_UPDATE_FLAG"
	"CONFIG_MANAGER_RESET_FLAG"
	"sodium-fingerprint.json"
	"*.bak"
	"xaeropatreon.txt"
	"jamlib/*"
	"fancymenu/user_variables.db"
	"fancymenu/legacy_checklist.txt"
	"euphoria_patcher/.data.json"
	"inventoryprofilesnext/*/*"
	"resourceful-config-web.json"

	# azalea writes this one into the export itself, and tfc-packcheck writes the
	# record of which of its changes it has already applied. Shipping either back
	# out of a dev instance would hand everyone this machine's state
	"azalea/options.json"
	"packcheck-applied.json"

	# leftovers from mods the pack dropped. Minecraft never deletes a config when
	# its mod goes away, so the dev instance keeps handing these back. Delete the
	# line if the mod ever comes back
	"moreculling.toml"
	"palladium_config.txt"
	"toadlib_config.txt"
	"roughlyenoughitems/*"
	"terralith.json"
)

# beats SKIP
KEEP=(
	"inventoryprofilesnext/integrationHints/*"
)

SERVER_ONLY=(
	"chunky/*"
	"servercore/*"
)

# hand-maintained files under overrides/server/config/ that a client instance
# cannot be the source of truth for. They are stashed across the rebuild below
# instead of being pulled from Prism.
#
# DistantHorizons.toml is here because only its [server] and [common] sections
# matter to the server, and a player's instance has no meaningful values for
# them. The shipped copy throttles LOD streaming so players on slow or
# high-latency links stop missing keepalives and getting kicked as "Timed out".
#
# tfc_playtime-common.toml is here because the mod is server only, so no
# player's instance ever generates it.
#
# armor-hider-server.json holds Armor Hider's server-wide settings, which are
# ORed with everyone's own rather than overridden by them, so the default of
# enableCombatDetection = true made every player's armor flash back on a hit
# with no way to turn it off client side. It only seeds a world that has no
# armor-hider.json yet; an existing world keeps its own copy and has to be
# edited there.
SERVER_HAND_WRITTEN=(
	"DistantHorizons.toml"
	"tfc_playtime-common.toml"
	"armor-hider-server.json"
)

# player preferences, safe to let people keep their own
CLIENT=(
	"*-client.toml"
	"*-client.json"
	"*-client.json5"
	"*/client.json5"
	"*/client.yaml"
	"nerb/compat/emi.yaml"
	"armor-hider.json"
	"armor-hider-presets.json"
	"armor_hud.json"
	"badoptimizations.txt"
	"BBEConfig.json"
	"chat_heads.json5"
	"chatanimation.json"
	"constantmusic.toml"
	"continuity.json"
	"DistantHorizons.toml"
	"distraction_free_recipes.json"
	"dynamic_fps.json"
	"emi.css"
	"emi_loot_config.toml"
	"emilink-common.toml"
	"entityculling.json"
	"euphoria_patcher/settings.toml"
	"exmi/*"
	"flerovium.json"
	"freecam.json5"
	"fzzy_config/*"
	"guideme.toml"
	"immediatelyfast.json"
	"inventoryprofilesnext/inventoryprofiles.json"
	"inventoryprofilesnext/integrationHints/*"
	"iris.properties"
	"iris-excluded.json"
	"ixeris.toml"
	"jade/*"
	"kerria.json"
	"kritter.json5"
	"lambdynlights.toml"
	"lighty/*"
	"midnightlib.json"
	"notenoughcrashes.json"
	"ok_zoomer/*"
	"sdrp-common.json5"
	"showyouridentity.json"
	"skinlayers.json"
	"sodium-options.json"
	"sodium-extra-options.json"
	"sodium-extra.properties"
	"transition.json"
	"trender.json"
	"xaero/*"
	"xaerohud.txt"
	"yacl.json5"
)

# options.txt lines the pack always ships, whatever the dev instance has set.
# these are the vanilla bindings and people expect them out of the box, so
# pulling from a left-handed instance with sneak on Z shouldn't inflict that on
# everyone. Create's shift and ctrl modifiers assume sneak and sprint sit here too
FORCE_OPTIONS=(
	'mainHand:"right"'
	"key_key.sneak:key.keyboard.left.shift"
	"key_key.sprint:key.keyboard.left.control"
)

matches() {
	local rel="$1"
	shift
	local pattern
	for pattern in "$@"; do
		# shellcheck disable=SC2053
		[[ "$rel" == $pattern ]] && return 0
	done
	return 1
}

force_options() {
	local file="$1"
	printf '%s\n' "${FORCE_OPTIONS[@]}" |
		awk -F: '
			NR == FNR { forced[$1] = $0; next }
			$1 in forced { print forced[$1]; delete forced[$1]; next }
			{ print }
			END { for (key in forced) print forced[key] }
		' - "$file" >"$file.tmp"
	mv "$file.tmp" "$file"
}

PRISM_CANDIDATES=(
	"$HOME/.local/share/PrismLauncher/instances"
	"$HOME/.var/app/org.prismlauncher.PrismLauncher/data/PrismLauncher/instances"
)

INSTANCES_DIR=""
for CANDIDATE in "${PRISM_CANDIDATES[@]}"; do
	if [[ -d "$CANDIDATE" ]]; then
		INSTANCES_DIR="$CANDIDATE"
		break
	fi
done

if [[ -z "$INSTANCES_DIR" ]]; then
	echo "Could not find a Prism Launcher instances directory."
	exit 1
fi

INSTANCES=()
for DIR in "$INSTANCES_DIR"/*/; do
	if [[ -f "$DIR/instance.cfg" ]]; then
		INSTANCES+=("$(basename "$DIR")")
	fi
done

if [[ ${#INSTANCES[@]} -eq 0 ]]; then
	echo "No Prism Launcher instances found in $INSTANCES_DIR"
	exit 1
fi

PS3="Pick an instance: "
select INSTANCE in "${INSTANCES[@]}"; do
	[[ -n "$INSTANCE" ]] && break
	echo "Invalid choice."
done

INSTANCE_MC_DIR="$INSTANCES_DIR/$INSTANCE/minecraft"

if [[ ! -f "$INSTANCE_MC_DIR/options.txt" ]]; then
	echo "options.txt not found at $INSTANCE_MC_DIR/options.txt"
	exit 1
fi

if [[ ! -d "$INSTANCE_MC_DIR/config" ]]; then
	echo "config directory not found at $INSTANCE_MC_DIR/config"
	exit 1
fi

echo ""
echo "Updating configs from instance: $INSTANCE"

STASH="$(mktemp -d)"
trap 'rm -rf "$STASH"' EXIT

N_HAND=0
for REL in "${SERVER_HAND_WRITTEN[@]}"; do
	if [[ -f "$SERVER_DEST/$REL" ]]; then
		mkdir -p "$(dirname "$STASH/$REL")"
		cp "$SERVER_DEST/$REL" "$STASH/$REL"
		N_HAND=$((N_HAND + 1))
	fi
done

rm -rf "$DEFAULTS_DEST" "$SHARED_DEST" "$SERVER_DEST"
mkdir -p "$DEFAULTS_DEST" "$SHARED_DEST" "$SERVER_DEST"

for REL in "${SERVER_HAND_WRITTEN[@]}"; do
	if [[ -f "$STASH/$REL" ]]; then
		mkdir -p "$(dirname "$SERVER_DEST/$REL")"
		cp "$STASH/$REL" "$SERVER_DEST/$REL"
	fi
done

cp "$INSTANCE_MC_DIR/options.txt" "$DEFAULTS_DEST/options.txt"
force_options "$DEFAULTS_DEST/options.txt"

N_CLIENT=0
N_SHARED=0
N_SERVER=0
N_SKIP=0

while IFS= read -r -d '' FILE; do
	REL="${FILE#"$INSTANCE_MC_DIR"/config/}"

	if matches "$REL" "${SKIP[@]}" && ! matches "$REL" "${KEEP[@]}"; then
		N_SKIP=$((N_SKIP + 1))
		continue
	fi

	if matches "$REL" "${SERVER_ONLY[@]}"; then
		DEST="$SERVER_DEST/$REL"
		N_SERVER=$((N_SERVER + 1))
	elif matches "$REL" "${CLIENT[@]}"; then
		DEST="$DEFAULTS_DEST/config/$REL"
		N_CLIENT=$((N_CLIENT + 1))
	else
		DEST="$SHARED_DEST/$REL"
		N_SHARED=$((N_SHARED + 1))
	fi

	mkdir -p "$(dirname "$DEST")"
	cp "$FILE" "$DEST"
done < <(find "$INSTANCE_MC_DIR/config" -type f -print0)

echo ""
printf '  %-28s %s\n' "defaults (player keeps)" "$N_CLIENT + options.txt"
printf '  %-28s %s\n' "shared (hard override)" "$N_SHARED"
printf '  %-28s %s\n' "server only" "$N_SERVER"
printf '  %-28s %s\n' "server hand-written (kept)" "$N_HAND"
printf '  %-28s %s\n' "skipped" "$N_SKIP"
echo ""
echo "Done. Check 'git status' - anything new in shared/ that is just a player"
echo "preference should be added to the CLIENT list in this script."
