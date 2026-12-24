#!/usr/bin/env bash
# Procura vulnerabilidades em uma imagem local. Falha se houver alguma alta ou crítica com correção
# disponível. Exceções justificadas e com prazo ficam em excecoes-de-vulnerabilidade.yaml.
#
# Uso: verificar-imagem.sh <imagem>
set -euo pipefail

PASTA="$(cd "$(dirname "$0")" && pwd)"

docker run --rm -v /var/run/docker.sock:/var/run/docker.sock -v "$PASTA:/regras:ro" \
    -v vulnerabilidades:/root/.cache aquasec/trivy:0.77.0 image --quiet --scanners vuln \
    --db-repository mirror.gcr.io/aquasec/trivy-db:2 --java-db-repository mirror.gcr.io/aquasec/trivy-java-db:1 \
    --severity HIGH,CRITICAL --ignore-unfixed --ignorefile /regras/excecoes-de-vulnerabilidade.yaml \
    --exit-code 1 "$1"
