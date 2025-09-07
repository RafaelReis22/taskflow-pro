#!/bin/bash
# Script executado automaticamente pelo Docker ao inicializar o PostgreSQL
# Cria banco de dados de testes se não existir

set -e

echo "Inicializando banco de dados de testes..."

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<-EOSQL
    -- Cria banco para testes de integração
    CREATE DATABASE taskflow_test
        OWNER "$POSTGRES_USER"
        ENCODING 'UTF8'
        LC_COLLATE 'en_US.utf8'
        LC_CTYPE 'en_US.utf8'
        TEMPLATE template0;

    GRANT ALL PRIVILEGES ON DATABASE taskflow_test TO "$POSTGRES_USER";
EOSQL

echo "Banco taskflow_test criado com sucesso."
