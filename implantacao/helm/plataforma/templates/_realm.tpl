{{/*
Monta o realm do fundo a partir de arquivos/realm.json: endereços, nome do fundo e, se houver, o
diretório corporativo. O arquivo é gerado do realm de demonstração, sem usuários nem segredos.
*/}}
{{- define "plataforma.realm" -}}
{{- $realm := .Files.Get "arquivos/realm.json" | fromJson -}}
{{- $origem := printf "https://%s" .Values.enderecos.plataforma -}}
{{- $_ := set $realm "realm" .Values.identidade.realm -}}
{{- $_ := set $realm "displayName" .Values.identidade.nomeDoFundo -}}
{{- range $realm.clients -}}
  {{- $_ := set . "redirectUris" (list (printf "%s/*" $origem)) -}}
  {{- $_ := set . "webOrigins" (list $origem) -}}
  {{- $_ := set .attributes "post.logout.redirect.uris" (printf "%s/*" $origem) -}}
{{- end -}}
{{- $diretorio := .Values.identidade.diretorio -}}
{{- $alias := printf "diretorio-%s" $diretorio.tipo -}}
{{- $provedores := list -}}
{{- $mapeadores := list -}}
{{- range $realm.identityProviders -}}
  {{- if eq .alias $alias -}}
    {{- $_ := set . "displayName" $diretorio.nome -}}
    {{- $_ := set . "config" (merge (dict) $diretorio.opcoes .config) -}}
    {{- if eq $diretorio.tipo "oidc" -}}
      {{- $_ := set .config "clientSecret" "${DIRETORIO_SEGREDO}" -}}
    {{- else -}}
      {{- $_ := set .config "entityId" (printf "https://%s/realms/%s" $.Values.enderecos.identidade $.Values.identidade.realm) -}}
    {{- end -}}
    {{- $provedores = append $provedores . -}}
  {{- end -}}
{{- end -}}
{{- range $realm.identityProviderMappers -}}
  {{- if eq .identityProviderAlias $alias -}}
    {{- $mapeadores = append $mapeadores . -}}
  {{- end -}}
{{- end -}}
{{- $_ := set $realm "identityProviders" $provedores -}}
{{- $_ := set $realm "identityProviderMappers" $mapeadores -}}
{{- $realm | toPrettyJson -}}
{{- end }}
