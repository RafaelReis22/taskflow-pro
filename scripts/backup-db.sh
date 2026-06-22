#!/bin/bash
# Gera um dump do Postgres e (opcionalmente) envia para S3/R2.
#
# Uso local (contra o Postgres do docker-compose):
#   ./scripts/backup-db.sh
#
# Uso em produção (variáveis vindas do ambiente real):
#   DB_HOST=prod-db DB_PORT=5432 DB_NAME=taskflow DB_USER=taskflow \
#   S3_BUCKET=taskflow-backups S3_ENDPOINT=https://... \
#   ./scripts/backup-db.sh
#
# Requer: pg_dump (client do Postgres) e, para upload, aws-cli configurado
# (ou S3_ACCESS_KEY/S3_SECRET_KEY exportados para usar com --profile).

set -euo pipefail

DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT_HOST:-${DB_PORT:-15432}}"
DB_NAME="${DB_NAME:-taskflow_dev}"
DB_USER="${DB_USER:-taskflow}"
export PGPASSWORD="${DB_PASSWORD:-taskflow_dev_pass}"

BACKUP_DIR="$(dirname "$0")/../backups"
mkdir -p "$BACKUP_DIR"

TIMESTAMP="$(date +%Y%m%d-%H%M%S)"
DUMP_FILE="$BACKUP_DIR/taskflow-${DB_NAME}-${TIMESTAMP}.dump"

echo "📦 Gerando dump de $DB_NAME em $DB_HOST:$DB_PORT..."
pg_dump -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" \
    --format=custom --compress=9 --file="$DUMP_FILE"

SIZE="$(du -h "$DUMP_FILE" | cut -f1)"
echo "✅ Dump gerado: $DUMP_FILE ($SIZE)"

if [[ -n "${S3_BUCKET:-}" ]]; then
    if ! command -v aws >/dev/null 2>&1; then
        echo "⚠️  S3_BUCKET definido mas aws-cli não está instalado — pulando upload."
        exit 0
    fi
    S3_PATH="s3://${S3_BUCKET}/db-backups/$(basename "$DUMP_FILE")"
    ENDPOINT_ARGS=()
    [[ -n "${S3_ENDPOINT:-}" ]] && ENDPOINT_ARGS=(--endpoint-url "$S3_ENDPOINT")
    echo "☁️  Enviando para $S3_PATH..."
    aws s3 cp "$DUMP_FILE" "$S3_PATH" "${ENDPOINT_ARGS[@]}"
    echo "✅ Upload concluído."
else
    echo "ℹ️  S3_BUCKET não definido — dump ficou apenas local em $BACKUP_DIR."
fi
