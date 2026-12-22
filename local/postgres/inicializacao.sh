#!/bin/sh
# Cria o usuário da aplicação, sem posse das tabelas, e o usuário e o banco do Keycloak, separados.
set -eu

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<SQL
CREATE USER aplicacao WITH PASSWORD '${APLICACAO_BANCO_SENHA}';
CREATE USER keycloak WITH PASSWORD '${KEYCLOAK_BANCO_SENHA}';
CREATE DATABASE keycloak OWNER keycloak;
SQL
