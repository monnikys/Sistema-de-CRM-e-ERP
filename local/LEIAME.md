# Ambiente local

Sobe o PostgreSQL e o Keycloak para desenvolvimento, com Docker Compose.

```bash
cd local
docker compose up -d
```

| Serviço | Endereço | Acesso |
| --- | --- | --- |
| PostgreSQL | `localhost:5432`, banco `sistema_crm_erp` | aplicação: `aplicacao` / `aplicacao_local`; dono das tabelas: `proprietario` / `proprietario_local` |
| Keycloak | `http://localhost:8180` | console de administração: `admin` / `admin_local` |

O Keycloak importa dois realms na primeira inicialização. Quem já tinha o ambiente local precisa recriá-lo (comando no fim desta página) para receber mudanças nos realms e o usuário `proprietario` do banco.

O realm `fundo-demonstracao` representa um fundo fictício, com:

- o cliente `frontend-web`, usado pela interface web (fluxo de autorização com PKCE);
- os perfis `administrador`, `gestor`, `atendente`, `auditor`, `encarregado` e `rh-patrocinador`;
- um usuário fictício por perfil: `administradora.teste`, `gestora.teste`, `atendente.teste`, `auditora.teste`, `encarregada.teste` e `rh.teste`;
- segundo fator obrigatório: no primeiro acesso, o Keycloak pede o cadastro de um aplicativo autenticador.

O realm `diretorio-demonstracao` simula o diretório corporativo do fundo, para testar o SSO. Na tela de login, escolha "Diretório do fundo (OpenID Connect)" ou "Diretório do fundo (SAML)" e entre com `helena.diretorio` (gestora) ou `rui.diretorio` (atendente).

Todos os usuários têm a senha `senha-local`. O funcionamento do login está em [Identidade, SSO e segundo fator](../docs/identidade-e-sso.md).

## Dados de demonstração

Com o banco vazio e o backend já iniciado ao menos uma vez (é ele que cria as tabelas), carregue um fundo com um plano BD, um plano CD, dois patrocinadores, três participantes, quatro oportunidades de adesão, quatro atendimentos e quatro cobranças, todos fictícios:

```bash
docker compose exec -T postgres psql -U proprietario -d sistema_crm_erp -v ON_ERROR_STOP=1 < postgres/dados-demonstracao.sql
```

O usuário `rh.teste` fica autorizado a ver só a segunda patrocinadora. Para testar a importação, entre como `gestora.teste` e envie [participantes-demonstracao.csv](importacao/participantes-demonstracao.csv) na tela Cargas: oito linhas são aceitas e duas, rejeitadas de propósito.

Para testar a adesão, preencha e envie uma proposta como `atendente.teste` e aprove-a como `gestora.teste`: quem envia não pode decidir.

Para testar o atendimento, entre como `atendente.teste` e abra a tela Atendimento, que já traz um caso atrasado. Quem carregou os dados antes deste módulo não precisa recriar o banco: basta registrar um atendimento novo.

Para testar a cobrança, entre como `gestora.teste` e abra a tela Cobrança, que já traz duas cobranças vencidas. Quem carregou os dados antes deste módulo não precisa recriar o banco: defina a regra em "Regras dos planos", programe um valor mensal na ficha de um participante e gere as cobranças do mês.

## Recomeçar do zero

Essas senhas valem apenas para o ambiente local e nunca devem ser usadas em homologação ou produção.

Para apagar os dados e recomeçar do zero:

```bash
docker compose down -v
```
