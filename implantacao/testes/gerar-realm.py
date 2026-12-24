#!/usr/bin/env python3
"""Gera o realm do pacote de implantação a partir do realm de demonstração.

Mantém um único lugar para perfis e fluxos de autenticação. Retira usuários, segredos e endereços
locais e acrescenta as regras de produção. Com --conferir, apenas verifica se o arquivo está em dia.
"""
import json
import pathlib
import sys

RAIZ = pathlib.Path(__file__).resolve().parents[2]
ORIGEM = RAIZ / "local/keycloak/fundo-demonstracao.json"
DESTINO = RAIZ / "implantacao/helm/plataforma/arquivos/realm.json"

# Opções dos provedores que não dependem do fundo; as demais vêm dos valores do ambiente.
OPCOES_COMUNS = {
    "useJwksUrl", "validateSignature", "pkceEnabled", "pkceMethod", "clientAuthMethod", "defaultScope",
    "syncMode", "useMetadataDescriptorUrl", "wantAssertionsSigned", "postBindingResponse",
    "postBindingAuthnRequest", "nameIDPolicyFormat", "principalType",
}

realm = json.loads(ORIGEM.read_text(encoding="utf-8"))
del realm["users"]
for provedor in realm["identityProviders"]:
    provedor["config"] = {k: v for k, v in provedor["config"].items() if k in OPCOES_COMUNS}
realm.update({
    "passwordPolicy": "length(14) and notUsername and notEmail and passwordHistory(5)",
    "permanentLockout": False,
    "failureFactor": 5,
    # Logins e alterações administrativas ficam registrados no banco por 180 dias e no log.
    "eventsEnabled": True,
    "eventsExpiration": 15552000,
    "eventsListeners": ["jboss-logging"],
    "adminEventsEnabled": True,
    "adminEventsDetailsEnabled": False,
})
texto = json.dumps(realm, ensure_ascii=False, indent=2) + "\n"

if "--conferir" in sys.argv:
    if not DESTINO.exists() or DESTINO.read_text(encoding="utf-8") != texto:
        sys.exit("O realm do pacote está desatualizado. Execute implantacao/testes/gerar-realm.py.")
else:
    DESTINO.write_text(texto, encoding="utf-8")
