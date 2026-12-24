# Sistema de CRM e ERP

Plataforma SaaS de relacionamento e gestão para fundos de pensão (entidades fechadas de previdência complementar, reguladas pela Previc).

## Documentação

- [Mapa de módulos](docs/mapa-de-modulos.md): módulos, prioridades (MVP, Fase 2 e Fase 3), ordem inicial e decisões registradas.
- [Arquitetura técnica da etapa 1](docs/arquitetura-etapa-1.md): fundação SaaS com ambiente dedicado por fundo, segurança, integração e escolha do backend.
- [Cronograma da etapa 1](docs/cronograma-etapa-1.md): fases, marcos, equipe sugerida, riscos e proposta de início do código.
- [Identidade, SSO e segundo fator](docs/identidade-e-sso.md): formas de entrada, perfis, restrição por plano e patrocinador e ligação com o diretório de cada fundo.
- [Auditoria, criptografia e LGPD](docs/auditoria-e-privacidade.md): trilha de auditoria, envio ao SIEM, chaves e atendimento a titulares.
- [Implantação em nuvem](docs/implantacao-em-nuvem.md): passo a passo na AWS e no Azure, na conta do fornecedor ou do fundo.
- [Continuidade e restauração](docs/continuidade-e-restauracao.md): cópias, recuperação e testes.
- [Preparação do teste de intrusão](docs/preparacao-teste-de-intrusao.md): escopo, controles e lacunas conhecidas.
- [Pacote de due diligence](docs/due-diligence.md): índice de evidências e pendências organizacionais.
- [CRM de adesão](docs/adesao.md): funil, contatos, proposta e inscrição no plano.
- [Atendimento com protocolo](docs/atendimento.md): registro, prazos, resposta e histórico.
- [Cobrança de contribuições](docs/cobranca.md): emissão, recebimentos, encargos e inadimplência.
- [Importação de participantes](docs/importacao-de-participantes.md): formato do arquivo e funcionamento das cargas.

## Estrutura do repositório

```text
backend/                Java 25, Spring Boot 4, Maven e Spring Modulith
frontend/               React, TypeScript e Vite
infra/terraform/        infraestrutura: comum/, aws/, azure/
implantacao/            pacote Helm, Argo CD, ferramentas de operação e testes
local/                  ambiente local com PostgreSQL e Keycloak
.github/workflows/      esteira de integração e entrega
docs/                   documentação
```

Os padrões de código, nomes e mensagens de commit estão no [guia de contribuição](CONTRIBUICAO.md).
