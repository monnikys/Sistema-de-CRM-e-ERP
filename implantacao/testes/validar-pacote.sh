#!/usr/bin/env bash
# Confere o pacote Helm com os valores de cada fundo de exemplo, sem precisar de cluster.
set -euo pipefail

RAIZ="$(cd "$(dirname "$0")/.." && pwd)"
PACOTE="$RAIZ/helm/plataforma"
SAIDA="$(mktemp -d)"
trap 'rm -rf "$SAIDA"' EXIT

"$RAIZ/testes/gerar-realm.py" --conferir

for ambiente in "$RAIZ"/fundos/*/*/; do
    nome="$(basename "$(dirname "$ambiente")")/$(basename "$ambiente")"
    valores=(-f "$ambiente/infraestrutura.yaml" -f "$ambiente/valores.yaml")
    helm lint --quiet --strict "$PACOTE" "${valores[@]}"
    helm template plataforma "$PACOTE" -n plataforma --kube-version 1.36.0 "${valores[@]}" > "$SAIDA/pacote.yaml"
    # Só o Keycloak pode gravar no próprio disco; nenhum contêiner pode ganhar privilégios.
    conteineres="$(grep -c 'imagePullPolicy:' "$SAIDA/pacote.yaml")"
    [ "$(grep -c 'allowPrivilegeEscalation: false' "$SAIDA/pacote.yaml")" -eq "$conteineres" ]
    [ "$(grep -c 'readOnlyRootFilesystem: true' "$SAIDA/pacote.yaml")" -eq "$((conteineres - 1))" ] || {
        echo "FALHA em $nome: há contêiner sem as restrições de segurança."
        exit 1
    }
    if grep -qiE '^\s*(value|password|senha): .*(senha|password)=' "$SAIDA/pacote.yaml"; then
        echo "FALHA em $nome: há senha em texto claro no pacote."
        exit 1
    fi
    echo "ok: $nome ($(grep -c '^kind:' "$SAIDA/pacote.yaml") recursos)"
done
