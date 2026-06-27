#!/bin/bash
# Gera par de chaves RSA (RS256) para assinatura JWT
# Execute UMA VEZ antes de rodar a aplicação pela primeira vez
# As chaves geradas NÃO devem ser commitadas no repositório

set -euo pipefail

KEYS_DIR="$(dirname "$0")/../taskflow-api/src/main/resources/keys"
mkdir -p "$KEYS_DIR"

PRIVATE_KEY="$KEYS_DIR/private.pem"
PUBLIC_KEY="$KEYS_DIR/public.pem"

if [[ -f "$PRIVATE_KEY" ]]; then
    echo "⚠️  Chaves já existem em $KEYS_DIR"
    echo "    Para regenerar, remova os arquivos e execute novamente."
    exit 0
fi

echo "🔐 Gerando par de chaves RSA 4096-bit..."

# Gera chave privada PKCS#8 (requerida pelo JJWT)
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:4096 \
    -out "$PRIVATE_KEY" 2>/dev/null

# Extrai chave pública
openssl rsa -pubout -in "$PRIVATE_KEY" -out "$PUBLIC_KEY" 2>/dev/null

# Permissões seguras — apenas o owner lê a chave privada
chmod 600 "$PRIVATE_KEY"
chmod 644 "$PUBLIC_KEY"

echo "✅ Chaves geradas com sucesso:"
echo "   Privada : $PRIVATE_KEY"
echo "   Pública : $PUBLIC_KEY"
echo ""
echo "⚠️  ATENÇÃO: As chaves privadas de PRODUÇÃO devem ser armazenadas"
echo "   em um gerenciador de secrets (AWS Secrets Manager, HashiCorp Vault)."
echo "   NUNCA commite os arquivos .pem no repositório."
