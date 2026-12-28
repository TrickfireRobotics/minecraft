#!/usr/bin/env bash

set -eu
cd "$(dirname "$0")"

# discord-bot/ is not under tools/ because it is a service, not a tool, but it
# installs the same way and nobody wants to remember a second command for it.
for tool in tools/*/ discord-bot/; do
    [ -f "$tool/pyproject.toml" ] || continue
    pipx install --force --editable "$tool"
done
