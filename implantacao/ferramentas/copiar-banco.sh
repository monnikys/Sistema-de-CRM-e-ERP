#!/usr/bin/env bash
# Copia cada banco para o armazenamento do fundo, cifrado com a chave pública do fundo.
#
# Conexão: PGHOST, PGPORT, PGUSER e PGPASSWORD do usuário "copia". Outras variáveis:
#   BANCOS         bancos separados por espaço
#   CHAVE_PUBLICA  chave pública age; a privada fica com o fundo, fora do ambiente
#   DESTINO        destino do rclone, por exemplo copias:balde/banco
set -euo pipefail
# shellcheck source=comum.sh
. "$(dirname "$0")/comum.sh"

: "${BANCOS:?}" "${CHAVE_PUBLICA:?}" "${DESTINO:?}"

momento="$(date -u +%Y%m%dT%H%M%SZ)"
for banco in $BANCOS; do
    arquivo="$banco-$momento.dump.age"
    # O conteúdo sai do banco já cifrado: nada em texto claro chega ao disco.
    pg_dump --format=custom --compress=zstd "$banco" | age -r "$CHAVE_PUBLICA" -o "$arquivo"
    enviar "$arquivo" "$(date -u +%Y/%m)/$arquivo"
    registrar "Cópia de $banco gravada: $(date -u +%Y/%m)/$arquivo ($(stat -c %s "$arquivo") bytes)."
    rm -f "$arquivo" "$arquivo.sha256"
done
