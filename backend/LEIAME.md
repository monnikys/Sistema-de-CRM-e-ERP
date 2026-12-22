# Backend

Monólito modular em Java 25 com Spring Boot 4 e Spring Modulith.

## Módulos

Cada pacote direto de `br.com.sistemacrmerp` é um módulo: `estrutura`, `pessoas`, `acesso`, `auditoria`, `privacidade`, `integracao` e `comum`. As regras de dependência entre eles estão no [guia de contribuição](../CONTRIBUICAO.md) e são verificadas pelo `ModularidadeTest`.

## Comandos

```bash
# Compila e executa todos os testes (o teste de integração precisa do Docker)
./mvnw verify

# Executa a aplicação, com o ambiente local já iniciado (veja ../local/LEIAME.md)
./mvnw spring-boot:run
```

A aplicação responde em `http://localhost:8080`. A verificação de saúde é pública em `/actuator/health`; as rotas em `/api/` exigem um token do Keycloak.

## API

| Rota | Conteúdo |
| --- | --- |
| `/api/sessao` | Usuário autenticado e perfis |
| `/api/entidade` | Dados do fundo (um por ambiente) |
| `/api/patrocinadores` | Patrocinadores e instituidores |
| `/api/planos` | Planos, com `/{id}/regulamentos` e `/{id}/convenios` |
| `/api/participantes` | Participantes, com `/{id}/inscricoes`; a pesquisa é `POST /api/participantes/pesquisa` |

- Erros seguem o padrão `application/problem+json`; em dados inválidos, `campos` traz a mensagem de cada campo.
- Nas alterações, envie a `versao` lida. Se outra pessoa tiver alterado o registro, a resposta é 409.
- O CPF é sempre devolvido mascarado e nunca vai no endereço da requisição, para não aparecer em logs de acesso.

## Configuração

| Variável | Uso | Valor local padrão |
| --- | --- | --- |
| `BANCO_URL` | Endereço JDBC do PostgreSQL | `jdbc:postgresql://localhost:5432/sistema_crm_erp` |
| `BANCO_USUARIO` | Usuário do banco | `aplicacao` |
| `BANCO_SENHA` | Senha do banco | `aplicacao_local` |
| `IDENTIDADE_EMISSOR` | Emissor dos tokens (realm do Keycloak do fundo) | `http://localhost:8180/realms/fundo-demonstracao` |
| `CORS_ORIGENS` | Origens do frontend autorizadas | `http://localhost:5173` |

As migrações de banco ficam em `src/main/resources/db/migracao` e são aplicadas pelo Flyway na inicialização.
