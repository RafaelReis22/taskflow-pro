#!/bin/bash
# Restaura um dump gerado por scripts/backup-db.sh num banco Postgres.
# Use isto para TESTAR o backup de verdade, não só confiar que ele existe.
#
# Uso (restaura num banco local limpo, por padrão taskflow_restore_test):
#   ./scripts/restore-db.sh backups/taskflow-taskflow_dev-20260702-030000.dump
#
# Uso apontando para outro host/banco:
#   DB_HOST=localhost DB_PORT_HOST=15432 RESTORE_DB_NAME=taskflow_restore_test \
#   ./scripts/restore-db.sh caminho/para/o.dump

set -euo pipefail

DUMP_FILE="${1:?Uso: ./scripts/restore-db.sh <arquivo.dump>}"
if [[ ! -f "$DUMP_FILE" ]]; then
    echo "❌ Arquivo não encontrado: $DUMP_FILE"
    exit 1
fi

DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT_HOST:-${DB_PORT:-15432}}"
DB_USER="${DB_USER:-taskflow}"
RESTORE_DB_NAME="${RESTORE_DB_NAME:-taskflow_restore_test}"
export PGPASSWORD="${DB_PASSWORD:-taskflow_dev_pass}"

echo "🗑️  Recriando banco de teste '$RESTORE_DB_NAME' em $DB_HOST:$DB_PORT..."
dropdb -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" --if-exists "$RESTORE_DB_NAME"
createdb -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" "$RESTORE_DB_NAME"

echo "📥 Restaurando $DUMP_FILE em $RESTORE_DB_NAME..."
pg_restore -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$RESTORE_DB_NAME" \
    --no-owner --no-privileges "$DUMP_FILE"

echo "✅ Restore concluído em '$RESTORE_DB_NAME'."
echo ""
echo "Próximo passo (validação real, não pule isto):"
echo "  DB_NAME=$RESTORE_DB_NAME DB_PORT_HOST=$DB_PORT ../scripts/run-maven.sh spring-boot:run"
echo "  # aponte a API pro banco restaurado e confira login, orgs, projetos,"
echo "  # tarefas, billing e anexos manualmente antes de considerar o backup confiável."
