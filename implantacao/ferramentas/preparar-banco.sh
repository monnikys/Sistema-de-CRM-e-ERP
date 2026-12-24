#!/usr/bin/env bash
# Cria os bancos e os usuários da plataforma e do Keycloak. Pode ser repetido: também atualiza as
# senhas quando elas mudam no cofre.
#
# Conexão: PGHOST, PGPORT, PGUSER e PGPASSWORD do administrador do servidor, que não precisa ser
# superusuário; basta poder criar bancos e usuários, como nos serviços gerenciados.
set -euo pipefail

: "${BANCO_NOME:?}" "${BANCO_KEYCLOAK:?}"
: "${SENHA_PROPRIETARIO:?}" "${SENHA_APLICACAO:?}" "${SENHA_KEYCLOAK:?}" "${SENHA_COPIA:?}"

executar() {
    psql -X -q -v ON_ERROR_STOP=1 "$@"
}

# As senhas são lidas do ambiente pelo próprio psql, para não aparecerem na lista de processos.
# O administrador recebe os papéis dos donos para poder criar bancos em nome deles.
executar -d postgres <<'SQL'
\getenv senha_proprietario SENHA_PROPRIETARIO
\getenv senha_aplicacao SENHA_APLICACAO
\getenv senha_keycloak SENHA_KEYCLOAK
\getenv senha_copia SENHA_COPIA
\getenv banco BANCO_NOME
\getenv banco_keycloak BANCO_KEYCLOAK

SELECT format('CREATE ROLE %I LOGIN', nome)
FROM unnest(ARRAY['proprietario', 'aplicacao', 'keycloak', 'copia']) AS nome
WHERE NOT EXISTS (SELECT FROM pg_roles WHERE rolname = nome) \gexec

ALTER ROLE proprietario PASSWORD :'senha_proprietario';
ALTER ROLE aplicacao PASSWORD :'senha_aplicacao';
ALTER ROLE keycloak PASSWORD :'senha_keycloak';
ALTER ROLE copia PASSWORD :'senha_copia';
-- As cópias só leem, mesmo que recebam uma permissão a mais por engano.
ALTER ROLE copia SET default_transaction_read_only = on;

SELECT format('GRANT %I TO CURRENT_USER WITH INHERIT TRUE, SET TRUE', nome)
FROM unnest(ARRAY['proprietario', 'keycloak']) AS nome
WHERE NOT (SELECT rolsuper FROM pg_roles WHERE rolname = current_user) \gexec

SELECT format('CREATE DATABASE %I OWNER %I', nome, dono)
FROM (VALUES (:'banco', 'proprietario'), (:'banco_keycloak', 'keycloak')) AS b (nome, dono)
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = nome) \gexec
SQL

# Restringe a conexão a quem usa cada banco e dá leitura ao usuário das cópias, inclusive nas
# tabelas que as próximas migrações criarem.
permissoes() {
    local dono="$1" usuarios="$2"
    BANCO_ATUAL="$3" DONO="$dono" USUARIOS="$usuarios" executar -d "$3" <<'SQL'
\getenv banco BANCO_ATUAL
\getenv dono DONO
\getenv usuarios USUARIOS
SET ROLE :"dono";
REVOKE ALL ON DATABASE :"banco" FROM PUBLIC;
SELECT format('GRANT CONNECT ON DATABASE %I TO %I', :'banco', nome)
FROM unnest(string_to_array(:'usuarios', ',')) AS nome \gexec
REVOKE ALL ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO copia;
GRANT SELECT ON ALL TABLES IN SCHEMA public TO copia;
GRANT SELECT ON ALL SEQUENCES IN SCHEMA public TO copia;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT SELECT ON TABLES TO copia;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT SELECT ON SEQUENCES TO copia;
SQL
}

permissoes proprietario aplicacao,copia "$BANCO_NOME"
permissoes keycloak copia "$BANCO_KEYCLOAK"

echo "Bancos $BANCO_NOME e $BANCO_KEYCLOAK preparados."
