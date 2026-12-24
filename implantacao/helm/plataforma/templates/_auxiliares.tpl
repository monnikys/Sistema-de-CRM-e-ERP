{{- define "plataforma.rotulos" -}}
app.kubernetes.io/part-of: plataforma
app.kubernetes.io/instance: {{ .Release.Name }}
app.kubernetes.io/version: {{ .Chart.AppVersion | quote }}
app.kubernetes.io/managed-by: {{ .Release.Service }}
helm.sh/chart: {{ printf "%s-%s" .Chart.Name .Chart.Version | replace "+" "_" }}
{{- end }}

{{/* Seletor de um componente: include "plataforma.seletor" (list . "backend") */}}
{{- define "plataforma.seletor" -}}
app.kubernetes.io/name: {{ index . 1 }}
app.kubernetes.io/instance: {{ (index . 0).Release.Name }}
{{- end }}

{{- define "plataforma.imagem" -}}
{{- $raiz := index . 0 -}}
{{- $nome := index . 1 -}}
{{- $imagem := printf "%s/%s" $raiz.Values.imagens.registro $nome -}}
{{- with index $raiz.Values.imagens.resumos $nome -}}
{{ $imagem }}@{{ . }}
{{- else -}}
{{ $imagem }}:{{ $raiz.Values.imagens.etiqueta | default $raiz.Chart.AppVersion }}
{{- end -}}
{{- end }}

{{/* Restrições comuns a todos os pods, no nível "restricted" do Kubernetes. */}}
{{- define "plataforma.segurancaPod" -}}
automountServiceAccountToken: false
{{- with .Values.imagens.credenciais }}
imagePullSecrets:
  {{- range . }}
  - name: {{ . }}
  {{- end }}
{{- end }}
securityContext:
  runAsNonRoot: true
  seccompProfile:
    type: RuntimeDefault
{{- end }}

{{- define "plataforma.segurancaConteiner" -}}
allowPrivilegeEscalation: false
readOnlyRootFilesystem: true
capabilities:
  drop: [ALL]
{{- end }}

{{/* Espalha as réplicas entre zonas e máquinas. */}}
{{- define "plataforma.distribuicao" -}}
topologySpreadConstraints:
  {{- range tuple "topology.kubernetes.io/zone" "kubernetes.io/hostname" }}
  - maxSkew: 1
    topologyKey: {{ . }}
    whenUnsatisfiable: ScheduleAnyway
    labelSelector:
      matchLabels:
        {{- include "plataforma.seletor" $ | nindent 8 }}
  {{- end }}
{{- end }}

{{- define "plataforma.jdbc" -}}
{{- $v := (index . 0).Values.banco -}}
jdbc:postgresql://{{ $v.endereco }}:{{ $v.porta }}/{{ index . 1 }}?sslmode={{ $v.modoTls }}&sslrootcert=/certificados/banco.pem
{{- end }}

{{- define "plataforma.volumeCertificados" -}}
- name: certificados
  configMap:
    name: certificados-do-banco
{{- end }}

{{- define "plataforma.montagemCertificados" -}}
- name: certificados
  mountPath: /certificados
  readOnly: true
{{- end }}

{{/* Variável lida de um Secret: include "plataforma.segredo" (list "NOME" "secret" "chave") */}}
{{- define "plataforma.segredo" -}}
- name: {{ index . 0 }}
  valueFrom:
    secretKeyRef:
      name: {{ index . 1 }}
      key: {{ index . 2 }}
{{- end }}

{{/* Variáveis de conexão do psql. */}}
{{- define "plataforma.conexaoPsql" -}}
- name: PGHOST
  value: {{ .Values.banco.endereco | quote }}
- name: PGPORT
  value: {{ .Values.banco.porta | quote }}
- name: PGSSLMODE
  value: {{ .Values.banco.modoTls }}
- name: PGSSLROOTCERT
  value: /certificados/banco.pem
{{- end }}

{{/* Muda o nome das tarefas quando a versão ou a configuração delas muda, pois Jobs são imutáveis. */}}
{{- define "plataforma.sufixoTarefa" -}}
{{- printf "%s|%s|%s" .Chart.Version (.Values.imagens | toJson) (.Values.banco | toJson) | sha256sum | trunc 8 -}}
{{- end }}
