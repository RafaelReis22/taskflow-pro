#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

cat <<'EOF'
TaskFlow Pro seed is not yet wired to the application runtime.
For a production-grade launch, this script should create a demo organization,
project, task, and a sample member invitation via the API once the seed endpoint is available.
EOF
