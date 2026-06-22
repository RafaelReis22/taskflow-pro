#!/bin/bash
# Rotaciona o par de chaves RSA usado para assinar tokens de acesso (JWT RS256).
#
# Por que isso é seguro sem downtime:
#   - Access tokens expiram em 15 minutos (app.jwt.access-token-expiry-minutes).
#   - Refresh tokens são opacos, gerados aleatoriamente e validados via hash no
#     banco (não são JWT assinados) — não dependem da chave RSA e continuam
#     válidos normalmente após a rotação.
#   - O frontend já intercepta 401 e chama /api/auth/refresh automaticamente
#     (ver taskflow-web/src/lib/api/axios.ts), reemitindo um novo access token
#     assinado pela chave nova de forma transparente para o usuário.
#
# Ou seja: nos 15 minutos após o deploy da chave nova, o pior caso é um usuário
# receber um único 401 silencioso seguido de refresh automático. Nenhuma sessão
# é derrubada.
#
# Uso:
#   ./scripts/rotate-jwt-keys.sh
#   # revise as chaves novas em taskflow-api/src/main/resources/keys/
#   # reinicie a API (ou faça o redeploy) para carregar a chave nova

set -euo pipefail

KEYS_DIR="$(dirname "$0")/../taskflow-api/src/main/resources/keys"
PRIVATE_KEY="$KEYS_DIR/private.pem"
PUBLIC_KEY="$KEYS_DIR/public.pem"
BACKUP_DIR="$KEYS_DIR/rotated-$(date +%Y%m%d-%H%M%S)"

if [[ ! -f "$PRIVATE_KEY" ]]; then
    echo "❌ Nenhuma chave existente em $KEYS_DIR — rode scripts/generate-keys.sh primeiro."
    exit 1
fi

mkdir -p "$BACKUP_DIR"
cp "$PRIVATE_KEY" "$PUBLIC_KEY" "$BACKUP_DIR/"
echo "📦 Backup da chave atual em $BACKUP_DIR"

echo "🔐 Gerando novo par de chaves RSA 4096-bit..."
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:4096 \
    -out "$PRIVATE_KEY" 2>/dev/null
openssl rsa -pubout -in "$PRIVATE_KEY" -out "$PUBLIC_KEY" 2>/dev/null
chmod 600 "$PRIVATE_KEY"
chmod 644 "$PUBLIC_KEY"

echo "✅ Chave rotacionada com sucesso."
echo ""
echo "Próximos passos em produção:"
echo "  1. Suba as novas taskflow-api/src/main/resources/keys/{private,public}.pem"
echo "     no seu gerenciador de secrets (Vault, AWS Secrets Manager, etc.)."
echo "  2. Reinicie/redeploy a API para carregar a chave nova."
echo "  3. Não é preciso invalidar sessões: refresh tokens continuam válidos"
echo "     e access tokens antigos expiram sozinhos em até 15 minutos."
echo ""
echo "⚠️  Recomendado: rotacione a cada 90 dias, ou imediatamente se a chave"
echo "   privada tiver sido exposta (nesse caso, também invalide todos os"
echo "   refresh tokens ativos via banco de dados)."
