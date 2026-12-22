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

O Keycloak importa na primeira inicialização o realm `fundo-demonstracao`, que representa um fundo fictício, com:

- o cliente `frontend-web`, usado pela interface web (fluxo de autorização com PKCE);
- os perfis `administrador`, `gestor` e `atendente`;
- dois usuários fictícios, `gestora.teste` e `atendente.teste`, ambos com a senha `senha-local`.

Essas senhas valem apenas para o ambiente local e nunca devem ser usadas em homologação ou produção.

Para apagar os dados e recomeçar do zero:

```bash
docker compose down -v
```
