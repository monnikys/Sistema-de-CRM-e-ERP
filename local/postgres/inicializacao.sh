#!/bin/sh
# Cria o usuário e o banco do Keycloak, separados do banco da aplicação.
set -eu

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<SQL
CREATE USER keycloak WITH PASSWORD '${KEYCLOAK_BANCO_SENHA}';
CREATE DATABASE keycloak OWNER keycloak;
SQL
