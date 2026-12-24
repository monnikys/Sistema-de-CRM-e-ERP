#!/usr/bin/env bash
# Funções usadas pelos demais programas desta pasta.
set -euo pipefail

registrar() {
    printf '%s %s\n' "$(date -u +%Y-%m-%dT%H:%M:%SZ)" "$*"
}

falhar() {
    registrar "ERRO: $*" >&2
    exit 1
}

# Grava o arquivo no destino e confere se o que chegou é o que foi enviado.
enviar() {
    local origem="$1" caminho="$2" local_soma remoto_soma
    rclone copyto --immutable "$origem" "$DESTINO/$caminho"
    local_soma="$(sha256sum "$origem" | cut -d' ' -f1)"
    remoto_soma="$(rclone cat "$DESTINO/$caminho" | sha256sum | cut -d' ' -f1)"
    [ "$local_soma" = "$remoto_soma" ] || falhar "o arquivo gravado em $caminho difere do original"
    printf '%s  %s\n' "$local_soma" "$(basename "$caminho")" > "$origem.sha256"
    rclone copyto --immutable "$origem.sha256" "$DESTINO/$caminho.sha256"
}

existe() {
    [ -n "$(rclone lsf "$DESTINO/$(dirname "$1")" --files-only --include "/$(basename "$1")" 2>/dev/null)" ]
}
