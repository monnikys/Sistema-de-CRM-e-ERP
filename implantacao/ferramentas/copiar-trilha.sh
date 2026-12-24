#!/usr/bin/env bash
# Copia a trilha de auditoria, um arquivo por dia (UTC), para o armazenamento imutável do fundo.
# Dias já copiados são ignorados; os que faltarem no período são recuperados.
#
# Usa as mesmas variáveis de copiar-banco.sh, com BANCO_NOME no lugar de BANCOS, e DIAS, a
# quantidade de dias anteriores a conferir.
set -euo pipefail
# shellcheck source=comum.sh
. "$(dirname "$0")/comum.sh"

: "${BANCO_NOME:?}" "${CHAVE_PUBLICA:?}" "${DESTINO:?}"

for ((atraso = ${DIAS:-7}; atraso >= 1; atraso--)); do
    dia="$(psql -X -At -d "$BANCO_NOME" -c "SELECT (now() AT TIME ZONE 'UTC')::date - $atraso")"
    caminho="${dia:0:4}/${dia:5:2}/trilha-$dia.jsonl.gz.age"
    if existe "$caminho.sha256"; then
        continue
    fi
    arquivo="trilha-$dia.jsonl.gz.age"
    # A saída simples do psql, uma linha por registro, preserva o JSON como ele está no banco.
    psql -X -At -v ON_ERROR_STOP=1 -v FETCH_COUNT=10000 -d "$BANCO_NOME" -c "
        SELECT to_jsonb(r) FROM registro_auditoria r
        WHERE momento >= '$dia'::timestamp AT TIME ZONE 'UTC'
          AND momento < ('$dia'::date + 1)::timestamp AT TIME ZONE 'UTC'
        ORDER BY id" | tee >(wc -l > total) | gzip -n | age -r "$CHAVE_PUBLICA" -o "$arquivo"
    enviar "$arquivo" "$caminho"
    registrar "Trilha de $dia gravada: $caminho ($(tr -d ' ' < total) registros)."
    rm -f "$arquivo" "$arquivo.sha256" total
done
registrar "Cópia da trilha em dia."
