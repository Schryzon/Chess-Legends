#!/usr/bin/env sh
set -eu
ROOT_DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
if ! command -v java >/dev/null 2>&1; then
    echo "Error: Java JDK 17+ was not found in PATH." >&2
    exit 1
fi
exec java "$ROOT_DIR/scripts/DemoLauncher.java" "$@"
