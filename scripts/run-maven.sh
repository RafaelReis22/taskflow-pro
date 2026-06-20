#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
API_DIR="$ROOT_DIR/taskflow-api"

if [ -x "$API_DIR/mvnw" ] && /bin/sh "$API_DIR/mvnw" -version >/dev/null 2>&1; then
  exec /bin/sh "$API_DIR/mvnw" "$@"
fi

exec mvn "$@"
