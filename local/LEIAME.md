# Ambiente local

Sobe o PostgreSQL e o Keycloak para desenvolvimento, com Docker Compose.

```bash
cd local
docker compose up -d
```

| Serviço | Endereço | Acesso |
| --- | --- | --- |
| PostgreSQL | `localhost:5432`, banco `sistema_crm_erp` | usuário `aplicacao`, senha `aplicacao_local` |
| Keycloak | `http://localhost:8180` | console de administração: `admin` / `admin_local` |

O Keycloak importa dois realms na primeira inicialização. Quem já tinha o ambiente local precisa recriá-lo (comando no fim desta página) para receber mudanças nos realms.

O realm `fundo-demonstracao` representa um fundo fictício, com:

- o cliente `frontend-web`, usado pela interface web (fluxo de autorização com PKCE);
- os perfis `administrador`, `gestor` e `atendente`;
- três usuários fictícios, `administradora.teste`, `gestora.teste` e `atendente.teste`;
- segundo fator obrigatório: no primeiro acesso, o Keycloak pede o cadastro de um aplicativo autenticador.

O realm `diretorio-demonstracao` simula o diretório corporativo do fundo, para testar o SSO. Na tela de login, escolha "Diretório do fundo (OpenID Connect)" ou "Diretório do fundo (SAML)" e entre com `helena.diretorio` (gestora) ou `rui.diretorio` (atendente).

Todos os usuários têm a senha `senha-local`. O funcionamento do login está em [Identidade, SSO e segundo fator](../docs/identidade-e-sso.md).

## Dados de demonstração

Com o banco vazio e o backend já iniciado ao menos uma vez (é ele que cria as tabelas), carregue um fundo com um plano BD, um plano CD e dois participantes fictícios:

```bash
docker compose exec -T postgres psql -U aplicacao -d sistema_crm_erp -v ON_ERROR_STOP=1 < postgres/dados-demonstracao.sql
```

## Recomeçar do zero

Essas senhas valem apenas para o ambiente local e nunca devem ser usadas em homologação ou produção.

Para apagar os dados e recomeçar do zero:

```bash
docker compose down -v
```
