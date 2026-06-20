#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

if ! command -v docker >/dev/null 2>&1; then
  echo "Docker is required to start the local stack." >&2
  exit 1
fi

if [ ! -f taskflow-api/src/main/resources/keys/private.pem ]; then
  echo "Generating local RSA keys for JWT..."
  ./scripts/generate-keys.sh
fi

if [ ! -d taskflow-web/node_modules ]; then
  echo "Installing web dependencies..."
  (cd taskflow-web && npm ci)
fi

echo "Starting local infrastructure..."
docker compose up -d postgres redis rabbitmq opa mailhog

echo "Launching backend..."
(
  cd taskflow-api
  ../scripts/run-maven.sh -q spring-boot:run > /tmp/taskflow-api.log 2>&1
) &

sleep 8

echo "Launching frontend..."
(
  cd taskflow-web
  npm run dev > /tmp/taskflow-web.log 2>&1
) &

echo "TaskFlow Pro is starting."
echo "- API: http://localhost:8080"
echo "- Web: http://localhost:3000"
echo "- API logs: tail -f /tmp/taskflow-api.log"
echo "- Web logs: tail -f /tmp/taskflow-web.log"
