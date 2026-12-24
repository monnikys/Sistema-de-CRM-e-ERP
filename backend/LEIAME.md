# Backend

Monólito modular em Java 25 com Spring Boot 4 e Spring Modulith.

## Módulos

Cada pacote direto de `br.com.sistemacrmerp` é um módulo: `estrutura`, `pessoas`, `adesao`, `atendimento`, `cobranca`, `acesso`, `auditoria`, `privacidade`, `integracao` e `comum`. As regras de dependência entre eles estão no [guia de contribuição](../CONTRIBUICAO.md) e são verificadas pelo `ModularidadeTest`.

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
| `/api/participantes` | Participantes, com `/{id}/inscricoes` e `/{id}/dados-bancarios`; a pesquisa é `POST /api/participantes/pesquisa` |
| `/api/adesao` | CRM de adesão: `/funil`, `/agenda` e `/oportunidades`, com `/{id}/etapa`, `/{id}/atividades` e `/{id}/propostas`; a pesquisa é `POST /api/adesao/oportunidades/pesquisa` |
| `/api/atendimentos` | Atendimento: `/painel`, `/assuntos`, `/pessoas/{id}` e `/{id}`, com `/andamentos`, `/encaminhamento`, `/espera`, `/classificacao`, `/prazo`, `/conclusao` e `/reabertura`; a pesquisa é `POST /api/atendimentos/pesquisa` |
| `/api/cobrancas` | Cobrança: `/painel`, `/inadimplencia`, `/regras/{planoId}`, `/programadas`, `/geracao`, `/pessoas/{id}` e `/{id}`, com `/contatos`, `/notificacao`, `/atualizacao`, `/recebimentos` e `/cancelamento`; a pesquisa é `POST /api/cobrancas/pesquisa` |
| `/api/cargas` | Importação de participantes, com `/{id}/reprocessamento` |
| `/api/autorizacoes` | Restrição de usuários a planos e patrocinadores |
| `/api/auditoria` | Consulta à trilha de auditoria |
| `/api/privacidade` | `/tratamentos`, `/pedidos` e `/titulares/{id}/relatorio` (LGPD) |

- Erros seguem o padrão `application/problem+json`; em dados inválidos, `campos` traz a mensagem de cada campo.
- Nas alterações, envie a `versao` lida. Se outra pessoa tiver alterado o registro, a resposta é 409.
- O CPF e os dados bancários são devolvidos mascarados, exceto no relatório do titular. O CPF nunca vai no endereço da requisição, para não aparecer em logs de acesso.

## Configuração

| Variável | Uso | Valor local padrão |
| --- | --- | --- |
| `BANCO_URL` | Endereço JDBC do PostgreSQL | `jdbc:postgresql://localhost:5432/sistema_crm_erp` |
| `BANCO_USUARIO` | Usuário do banco | `aplicacao` |
| `BANCO_SENHA` | Senha do banco | `aplicacao_local` |
| `BANCO_MIGRACAO_USUARIO` | Dono das tabelas, usado só nas migrações; em produção, deve ser diferente de `BANCO_USUARIO` | `proprietario` |
| `BANCO_MIGRACAO_SENHA` | Senha do dono das tabelas | `proprietario_local` |
| `APLICACAO_CRIPTOGRAFIA_*` | Chaves de criptografia, obrigatórias (veja [Auditoria, criptografia e LGPD](../docs/auditoria-e-privacidade.md)) | Chaves públicas de `application-local.yml` |
| `IDENTIDADE_EMISSOR` | Emissor dos tokens (realm do Keycloak do fundo) | `http://localhost:8180/realms/fundo-demonstracao` |
| `CORS_ORIGENS` | Origens do frontend autorizadas | `http://localhost:5173` |
| `CARGA_TAMANHO_MAXIMO` | Tamanho máximo do arquivo de carga | `20MB` |
| `LOGS_FORMATO` | `ecs` grava os logs em JSON para o SIEM | Texto comum |
| `CABECALHOS_ENCAMINHADOS` | `native` quando houver um balanceador à frente, para a auditoria gravar o endereço real | `none` |
| `TELEMETRIA_ATIVA`, `TELEMETRIA_URL` | Envio de métricas e rastreamento a um coletor OpenTelemetry | `false`, `http://localhost:4318` |

O comando `spring-boot:run` usa o perfil `local`, com chaves de desenvolvimento que estão no repositório. Nunca ative esse perfil em homologação ou produção. Sem ele, a aplicação só inicia com as chaves configuradas.

Com o perfil `migracao`, a aplicação aplica as migrações e encerra. É assim que o pacote de implantação atualiza o banco: só essa tarefa recebe a senha do dono das tabelas, e a API roda com `SPRING_FLYWAY_ENABLED=false`.

As migrações de banco ficam em `src/main/resources/db/migracao` (a migração 5, que cifra dados, é a classe `V5__Cifra_cpf_e_dados_bancarios`) e são aplicadas pelo Flyway na inicialização.
