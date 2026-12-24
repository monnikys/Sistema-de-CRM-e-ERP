# Guia de contribuição

Este guia define os padrões do repositório. Toda alteração deve segui-lo; a revisão de código verifica estes pontos.

## Idioma e nomes

- Todo o material do projeto é escrito em português: documentação, nomes de classes, métodos, variáveis, tabelas, colunas, mensagens de commit e comentários.
- Termos técnicos sem tradução consagrada podem ser mantidos (por exemplo, `token`, `endpoint`, `commit`), mas sempre que houver equivalente em português, ele deve ser preferido.
- Palavras reservadas da linguagem, nomes de bibliotecas e convenções obrigatórias de frameworks (por exemplo, `main`, `application.yml`, `package-info.java`) permanecem como exigidos.
- Nomes de domínio seguem o vocabulário das EFPC e da Previc: entidade, plano, patrocinador, instituidor, participante, assistido, beneficiário, CNPB, regulamento.
- Identificadores em Java e TypeScript não usam acentos nem cedilha (`Patrocinador`, `situacaoCadastral`, `regulamentoVigente`). Textos exibidos ao usuário e documentação usam acentuação normal.

## Estrutura do repositório

| Pasta | Conteúdo |
| --- | --- |
| `backend/` | Java 25, Spring Boot 4, Maven e Spring Modulith (monólito modular) |
| `frontend/` | React, TypeScript e Vite |
| `infra/terraform/` | Infraestrutura por nuvem: `comum/`, `aws/`, `azure/` |
| `implantacao/` | Pacote Helm, configuração do Argo CD, ferramentas de operação e testes de implantação |
| `local/` | Ambiente local com Docker Compose (PostgreSQL e Keycloak) |
| `.github/workflows/` | Esteira de integração e entrega |
| `docs/` | Documentação de arquitetura, módulos e cronograma |

## Módulos do backend

O backend é um monólito modular. Cada módulo é um pacote direto de `br.com.sistemacrmerp`:

| Módulo | Responsabilidade |
| --- | --- |
| `estrutura` | Entidade, planos (CNPB, modalidade BD, CD ou CV, regulamento com vigência) e patrocinadores |
| `pessoas` | Participantes, assistidos e dependentes |
| `adesao` | CRM de adesão: oportunidades, contatos, agenda e propostas |
| `atendimento` | Pedidos e manifestações com protocolo, prazo por assunto e histórico |
| `cobranca` | Contribuições pagas diretamente ao fundo, recebimentos, encargos e inadimplência |
| `acesso` | Perfis, permissões e restrição por plano e patrocinador |
| `auditoria` | Trilha de auditoria somente de inserção |
| `privacidade` | LGPD: inventário de dados, relatórios e pedidos de titulares |
| `comum` | Tratamento de erros, relógio e tipos compartilhados, sem regra de negócio |
| `integracao` | Importação de arquivos e conectores com o sistema atual do fundo |

Regras:

- Um módulo só acessa outro pelo que está no pacote raiz do outro módulo (sua interface pública). Subpacotes como `interno` são privados.
- A comunicação entre módulos deve preferir eventos de aplicação a chamadas diretas.
- O teste de modularidade (`ModularidadeTest`) falha se alguma dessas regras for violada; ele não pode ser desativado.

## Mensagens de commit

- Escritas em português, no presente do indicativo e na terceira pessoa: "Adiciona cadastro de patrocinador", "Corrige validação do CNPB".
- Primeira linha com até 72 caracteres, sem ponto final.
- Quando necessário, uma linha em branco e um corpo explicando o motivo da alteração.
- Um commit trata de um único assunto.

## Ramos e revisão

- O ramo principal é `main` e deve estar sempre pronto para ser implantado em homologação.
- Novas alterações são feitas em ramos com prefixo pelo tipo: `funcionalidade/`, `correcao/`, `documentacao/`, `infra/`.
- Toda alteração no `main` passa pela esteira de integração (compilação, testes e análise de dependências) sem falhas.

## Qualidade e segurança

- Toda regra de negócio nova tem teste automatizado.
- Dados pessoais (CPF, dados bancários, dados de saúde) nunca aparecem em logs, mensagens de erro ou dados de teste reais. Use apenas dados fictícios.
- Senhas, chaves e certificados nunca são versionados. Segredos locais ficam em arquivos `.env`, que o Git ignora.
- Alterações em `infra/`, `implantacao/` ou nos `Dockerfile` são testadas pela esteira em um cluster local. Vulnerabilidades altas ou críticas com correção disponível bloqueiam a entrega; exceções exigem motivo e prazo em `implantacao/testes/excecoes-de-vulnerabilidade.yaml`.
- Dependências novas devem ter manutenção ativa e licença compatível com uso comercial.

## Ambiente de desenvolvimento

Pré-requisitos: Java 25, Node.js 22 ou superior e Docker.

As instruções de execução de cada parte estão no `LEIAME.md` da respectiva pasta.
