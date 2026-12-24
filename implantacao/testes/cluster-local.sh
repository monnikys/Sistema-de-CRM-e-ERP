#!/usr/bin/env bash
# Implanta o pacote Helm em um cluster k3s descartável, dentro do Docker, e confere o essencial:
# migrações, rotas, isolamento de rede, cópias e restauração. Precisa de docker, helm, kubectl,
# openssl e das três imagens da plataforma com a etiqueta "plataforma.teste/<nome>:teste".
#
# Em máquinas com cgroup v1, use OPCOES_K3S=--kubelet-arg=fail-cgroupv1=false. Outras opções do
# contêiner, como volumes, podem ser passadas em OPCOES_DOCKER.
# Com MANTER=sim, o cluster continua no ar ao final (docker rm -f cluster-teste para apagar).
set -euo pipefail

RAIZ="$(cd "$(dirname "$0")/.." && pwd)"
VERSAO_K3S="${VERSAO_K3S:-v1.36.8-k3s1}"
TRABALHO="$(mktemp -d)"
export KUBECONFIG="$TRABALHO/kubeconfig"
NS=plataforma

encerrar() {
    local codigo=$?
    if [ "$codigo" -ne 0 ]; then
        kubectl -n "$NS" get pods,jobs 2>/dev/null || true
        kubectl -n "$NS" logs -l app.kubernetes.io/part-of=plataforma --tail=20 2>/dev/null || true
    fi
    if [ "${MANTER:-nao}" = sim ]; then
        echo "Cluster mantido. KUBECONFIG=$KUBECONFIG"
    else
        docker rm -f cluster-teste >/dev/null 2>&1 || true
        rm -rf "$TRABALHO"
    fi
    exit "$codigo"
}
trap encerrar EXIT

etapa() { printf '\n== %s\n' "$*"; }
conferir() {
    local descricao="$1" esperado="$2" obtido="$3"
    if [ "$esperado" = "$obtido" ]; then
        echo "ok: $descricao"
    else
        echo "FALHA: $descricao (esperado: $esperado; obtido: $obtido)"
        exit 1
    fi
}

etapa "Cria o cluster"
docker rm -f cluster-teste >/dev/null 2>&1 || true
# shellcheck disable=SC2086 # as opções extras são separadas por espaço
docker run -d --name cluster-teste --privileged --tmpfs /run --tmpfs /var/run \
    -p 127.0.0.1:16443:6443 -p 127.0.0.1:18443:443 ${OPCOES_DOCKER:-} \
    "rancher/k3s:$VERSAO_K3S" server --disable=metrics-server,local-storage --tls-san=127.0.0.1 ${OPCOES_K3S:-} >/dev/null
until docker exec cluster-teste kubectl get --raw=/readyz >/dev/null 2>&1; do sleep 1; done
docker exec cluster-teste cat /etc/rancher/k3s/k3s.yaml | sed 's/:6443/:16443/' > "$KUBECONFIG"
docker save postgres:18-alpine keycloak/keycloak:26.8.4 plataforma.teste/{backend,frontend,ferramentas}:teste \
    | docker exec -i cluster-teste ctr -n k8s.io images import - >/dev/null

etapa "Gera certificados e chaves descartáveis"
certificado() {
    openssl req -x509 -newkey rsa:2048 -nodes -days 2 -subj "/CN=$2" -addext "subjectAltName=$3" \
        -keyout "$TRABALHO/$1.key" -out "$TRABALHO/$1.crt" 2>/dev/null
}
certificado banco servidor-banco "DNS:servidor-banco.infraestrutura.svc.cluster.local"
certificado entrada plataforma.teste "DNS:plataforma.teste,DNS:identidade.teste"
docker run --rm plataforma.teste/ferramentas:teste age-keygen > "$TRABALHO/chave-age" 2>/dev/null
cp -r "$RAIZ/helm/plataforma" "$TRABALHO/pacote"
cp "$TRABALHO/banco.crt" "$TRABALHO/pacote/arquivos/certificados/teste.pem"

etapa "Prepara o banco e o armazenamento de teste"
kubectl create namespace infraestrutura
kubectl -n infraestrutura create secret tls tls-banco --cert="$TRABALHO/banco.crt" --key="$TRABALHO/banco.key"
kubectl apply -f "$RAIZ/testes/infraestrutura-de-teste.yaml" >/dev/null
kubectl create namespace "$NS"
# O namespace recusa qualquer pod que não siga o nível mais restrito de segurança.
kubectl label namespace "$NS" pod-security.kubernetes.io/enforce=restricted >/dev/null
segredo() { kubectl -n "$NS" create secret generic "$@" >/dev/null; }
for usuario in proprietario aplicacao keycloak copia; do
    segredo "banco-$usuario" --from-literal=senha="senha-de-teste-$usuario"
done
segredo administrador-banco --from-literal=username=administrador --from-literal=password=administrador-de-teste
segredo identidade --from-literal=administrador=administrador-de-teste --from-literal=diretorio=segredo-de-teste
segredo criptografia --from-literal=APLICACAO_CRIPTOGRAFIA_CHAVEATUAL=c1 \
    --from-literal=APLICACAO_CRIPTOGRAFIA_CHAVES_C1="$(openssl rand -base64 32)" \
    --from-literal=APLICACAO_CRIPTOGRAFIA_CHAVEINDICE="$(openssl rand -base64 32)"
kubectl -n "$NS" create secret tls tls-teste --cert="$TRABALHO/entrada.crt" --key="$TRABALHO/entrada.key" >/dev/null
kubectl -n infraestrutura rollout status deployment/servidor-banco --timeout=120s

etapa "Instala o pacote"
instalar() {
    helm upgrade --install plataforma "$TRABALHO/pacote" -n "$NS" -f "$RAIZ/testes/valores-de-teste.yaml" \
        --set copias.chavePublica="$(grep -o 'age1[a-z0-9]*' "$TRABALHO/chave-age")" "$@" >/dev/null
}
instalar
kubectl -n "$NS" wait --for=condition=complete job --all --timeout=300s
for componente in identidade backend frontend; do
    kubectl -n "$NS" rollout status "deployment/$componente" --timeout=300s
done

etapa "Confere as rotas"
kubectl -n kube-system wait --for=create deployment/traefik --timeout=180s >/dev/null
kubectl -n kube-system rollout status deployment/traefik --timeout=180s >/dev/null
pedir() {
    curl -s --cacert "$TRABALHO/entrada.crt" --connect-to "::127.0.0.1:18443" "$@"
}
codigo() { pedir -o /dev/null -w '%{http_code}' "$1"; }
for _ in $(seq 30); do [ "$(codigo https://plataforma.teste/saude)" = 200 ] && break; sleep 2; done
conferir "a interface responde" 200 "$(codigo https://plataforma.teste/)"
conferir "a API exige autenticação" 401 "$(codigo https://plataforma.teste/api/sessao)"
conferir "o realm do fundo responde com o endereço público" https://identidade.teste/realms/fundo \
    "$(pedir https://identidade.teste/realms/fundo/.well-known/openid-configuration | grep -o '"issuer":"[^"]*' | cut -d'"' -f4)"
conferir "o console de administração não é exposto" 404 "$(codigo https://identidade.teste/admin/)"
conferir "o realm de administração não é exposto" 404 "$(codigo https://identidade.teste/realms/master)"
conferir "as métricas não são expostas" 404 "$(codigo https://identidade.teste/metrics)"
conferir "a verificação de saúde do backend não é exposta" 0 \
    "$(pedir https://plataforma.teste/actuator/health | grep -c '"status"' || true)"
conferir "a interface aponta para o Keycloak do fundo" 1 \
    "$(pedir https://plataforma.teste/configuracao.js | grep -c 'https://identidade.teste')"

etapa "Confere a API com um usuário de teste"
kc() { kubectl -n "$NS" exec deployment/identidade -- /opt/keycloak/bin/kcadm.sh "$@" --config /tmp/kcadm.config; }
kc config credentials --server http://localhost:8080 --realm master --user implantacao --password administrador-de-teste
# Cliente temporário, só para obter um token sem navegador.
kc create clients -r fundo -s clientId=teste -s publicClient=false -s secret=teste -s serviceAccountsEnabled=true
kc add-roles -r fundo --uusername service-account-teste --rolename administrador
token() {
    pedir -d grant_type=client_credentials -d client_id=teste -d client_secret=teste \
        https://identidade.teste/realms/fundo/protocol/openid-connect/token | grep -o '"access_token":"[^"]*' | cut -d'"' -f4
}
TOKEN="$(token)"
conferir "a API aceita o token do fundo" 200 \
    "$(pedir -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $TOKEN" https://plataforma.teste/api/sessao)"
conferir "o cadastro grava no banco" 201 \
    "$(pedir -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
        -d '{"cnpj":"11222333000181","razaoSocial":"Patrocinadora de Teste","tipo":"PATROCINADOR"}' \
        https://plataforma.teste/api/patrocinadores)"

etapa "Confere o isolamento de rede"
# O frontend não deve alcançar nem o banco nem o Keycloak; o backend não deve sair para a internet.
alcanca() {
    kubectl -n "$NS" exec "deployment/$1" -- timeout 4 bash -c "</dev/tcp/$2/$3" >/dev/null 2>&1 && echo sim || echo nao
}
BANCO=servidor-banco.infraestrutura.svc.cluster.local
conferir "o backend alcança o banco" sim "$(alcanca backend "$BANCO" 5432)"
conferir "o backend não alcança o armazenamento" nao "$(alcanca backend armazenamento.infraestrutura.svc.cluster.local 443)"
conferir "o Keycloak não alcança o backend" nao "$(alcanca identidade backend 8080)"
conferir "o frontend não alcança o Keycloak" nao "$(kubectl -n "$NS" exec deployment/frontend -- \
    wget -q -T 4 -O /dev/null http://identidade:8080/realms/fundo >/dev/null 2>&1 && echo sim || echo nao)"

etapa "Copia e restaura"
sql() { kubectl -n infraestrutura exec -i deployment/servidor-banco -- psql -X -At -U postgres -v ON_ERROR_STOP=1 "$@"; }
# Um registro de ontem, para haver um dia fechado a copiar.
sql -d sistema_crm_erp -c "INSERT INTO registro_auditoria (momento, usuario, acao, recurso, detalhes)
    VALUES (now() - interval '1 day', 'teste', 'CONSULTA', 'teste', '{\"texto\": \"aspas \\\" e acentuação\"}')" >/dev/null
for tarefa in copia-do-banco copia-da-trilha; do
    kubectl -n "$NS" create job --from="cronjob/$tarefa" "$tarefa-teste" >/dev/null
    kubectl -n "$NS" wait --for=condition=complete "job/$tarefa-teste" --timeout=120s >/dev/null
    kubectl -n "$NS" logs "job/$tarefa-teste"
done
copia="$(kubectl -n "$NS" logs job/copia-do-banco-teste | grep -o '[0-9/]*/sistema_crm_erp-[^ ]*age')"
kubectl -n infraestrutura create secret generic chave-age --from-file="chave=$TRABALHO/chave-age" >/dev/null
kubectl -n infraestrutura apply -f - >/dev/null <<YAML
apiVersion: batch/v1
kind: Job
metadata: { name: restauracao }
spec:
  backoffLimit: 0
  template:
    spec:
      restartPolicy: Never
      securityContext: { fsGroup: 10002 }
      containers:
        - name: restauracao
          image: plataforma.teste/ferramentas:teste
          imagePullPolicy: Never
          command: [/ferramentas/restaurar-banco.sh, "$copia", restaurado, proprietario, /segredo/chave]
          env:
            - { name: PGHOST, value: servidor-banco }
            - { name: PGUSER, value: administrador }
            - { name: PGPASSWORD, value: administrador-de-teste }
            - { name: DESTINO, value: "copias:copias/banco" }
            - { name: RCLONE_CONFIG_COPIAS_TYPE, value: s3 }
            - { name: RCLONE_CONFIG_COPIAS_PROVIDER, value: Rclone }
            - { name: RCLONE_CONFIG_COPIAS_ENDPOINT, value: "http://armazenamento:443" }
            - { name: RCLONE_CONFIG_COPIAS_ACCESS_KEY_ID, value: chave }
            - { name: RCLONE_CONFIG_COPIAS_SECRET_ACCESS_KEY, value: segredo }
          volumeMounts:
            - { name: trabalho, mountPath: /trabalho }
            - { name: chave, mountPath: /segredo }
      volumes:
        - { name: trabalho, emptyDir: {} }
        - { name: chave, secret: { secretName: chave-age } }
YAML
kubectl -n infraestrutura wait --for=condition=complete job/restauracao --timeout=120s >/dev/null
kubectl -n infraestrutura logs job/restauracao
# Compara linha a linha, com uma soma por tabela; a cópia foi feita depois da última gravação.
somas() {
    sql -d "$1" -c "SELECT format('SELECT %L, count(*), md5(string_agg(t::text, chr(10) ORDER BY t::text)) FROM %I t', tablename, tablename)
        FROM pg_tables WHERE schemaname = 'public' ORDER BY 1" | sed 's/$/;/' | sql -d "$1"
}
conferir "o banco restaurado é idêntico ao original" "$(somas sistema_crm_erp)" "$(somas restaurado)"

etapa "Troca para o banco restaurado, como em uma recuperação real"
instalar --set banco.nome=restaurado
kubectl -n "$NS" wait --for=condition=complete job -l app.kubernetes.io/instance=plataforma --timeout=300s >/dev/null
kubectl -n "$NS" rollout status deployment/backend --timeout=300s
TOKEN="$(token)"
conferir "a plataforma lê os dados restaurados" 1 \
    "$(pedir -H "Authorization: Bearer $TOKEN" https://plataforma.teste/api/patrocinadores | grep -c 'Patrocinadora de Teste')"

echo
echo "Todos os testes do cluster passaram."
