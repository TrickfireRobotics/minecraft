#!/usr/bin/env bash

set -eu
cd "$(dirname "$0")"

for tool in tools/*/; do
    [ -f "$tool/pyproject.toml" ] || continue
    pipx install --force --editable "$tool"
done
