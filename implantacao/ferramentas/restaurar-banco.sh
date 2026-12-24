#!/usr/bin/env bash
# Restaura uma cópia em um banco novo e confere o resultado. Nunca grava sobre um banco existente.
#
# Uso: restaurar-banco.sh <caminho da cópia> <banco novo> <dono> <arquivo da chave privada age>
# Conexão: PGHOST, PGPORT, PGUSER e PGPASSWORD do administrador do servidor. DESTINO é o mesmo da cópia.
set -euo pipefail
# shellcheck source=comum.sh
. "$(dirname "$0")/comum.sh"

[ $# -eq 4 ] || falhar "uso: restaurar-banco.sh <caminho da cópia> <banco novo> <dono> <chave privada>"
: "${DESTINO:?}"
caminho="$1" banco="$2" dono="$3" chave="$4"
inicio="$(date +%s)"

[ "$(psql -X -At -d postgres -v nome="$banco" <<< "SELECT count(*) FROM pg_database WHERE datname = :'nome'")" = 0 ] \
    || falhar "o banco $banco já existe"

arquivo="$(basename "$caminho")"
rclone copyto "$DESTINO/$caminho" "$arquivo"
rclone copyto "$DESTINO/$caminho.sha256" "$arquivo.sha256"
sha256sum -c "$arquivo.sha256" >/dev/null || falhar "a cópia está corrompida"

psql -X -q -v ON_ERROR_STOP=1 -d postgres -v nome="$banco" -v dono="$dono" \
    <<< 'CREATE DATABASE :"nome" OWNER :"dono"; REVOKE ALL ON DATABASE :"nome" FROM PUBLIC;'
# As tabelas voltam com o mesmo dono e as mesmas permissões, inclusive as que protegem a trilha.
age -d -i "$chave" "$arquivo" \
    | pg_restore --exit-on-error --no-owner --role="$dono" --dbname="$banco"

consulta() {
    psql -X -At -v ON_ERROR_STOP=1 -d "$banco" -c "$1"
}
tabelas="$(consulta "SELECT count(*) FROM pg_tables WHERE schemaname = 'public'")"
[ "$tabelas" -gt 0 ] || falhar "nenhuma tabela foi restaurada"
if [ "$(consulta "SELECT to_regclass('public.registro_auditoria') IS NOT NULL")" = t ]; then
    [ "$(consulta "SELECT count(*) FROM pg_trigger WHERE tgname = 'auditoria_somente_insercao' AND tgenabled = 'O'")" = 1 ] \
        || falhar "a proteção da trilha de auditoria não foi restaurada"
    consulta "SELECT 'Último registro da trilha: ' || coalesce(max(momento)::text, 'nenhum') FROM registro_auditoria"
fi
rm -f "$arquivo" "$arquivo.sha256"
registrar "Banco $banco restaurado e conferido: $tabelas tabelas em $(($(date +%s) - inicio)) segundos."
