# Pacote de due diligence

Índice das evidências que um fundo costuma pedir na avaliação do fornecedor. "Pronto" significa que existe no repositório e foi testado localmente; nada foi ainda auditado por terceiros.

## Técnico

| Tema | Situação | Evidência |
| --- | --- | --- |
| Arquitetura e segregação por fundo | Pronto | [Arquitetura](arquitetura-etapa-1.md), [Implantação em nuvem](implantacao-em-nuvem.md) |
| Identidade, segundo fator e perfis | Pronto | [Identidade e SSO](identidade-e-sso.md) |
| Trilha de auditoria, criptografia e LGPD | Pronto, com pendências listadas | [Auditoria e privacidade](auditoria-e-privacidade.md) |
| Cópias e recuperação | Procedimento testado localmente; tempos a medir | [Continuidade e restauração](continuidade-e-restauracao.md) |
| Desenvolvimento seguro | Pronto | [Guia de contribuição](../CONTRIBUICAO.md), esteiras em `.github/workflows` |
| Infraestrutura como código | Escrita e validada; nunca aplicada em nuvem | [Terraform](../infra/terraform/LEIAME.md) |
| Teste de intrusão independente | Não realizado | [Preparação](preparacao-teste-de-intrusao.md) |
| Localização dos dados | Brasil por padrão | [Terraform](../infra/terraform/LEIAME.md) |

## Organizacional

Estes itens não são código e dependem da empresa. Nenhum foi iniciado neste repositório.

- [ ] Política de segurança da informação e política de privacidade
- [ ] Encarregado pelo tratamento de dados do fornecedor (LGPD, art. 41)
- [ ] Contrato de tratamento de dados com o fundo (controlador e operador)
- [ ] Plano de resposta a incidentes, com prazos e contatos de comunicação ao fundo
- [ ] Controle de acesso da equipe de operação: contas nominais, segundo fator, revisão periódica
- [ ] Lista de suboperadores (provedor de nuvem, GitHub e outros)
- [ ] Acordo de nível de serviço, com RPO e RTO
- [ ] Seguro de responsabilidade cibernética
- [ ] Planejamento das certificações ISO/IEC 27001 e SOC 2
- [ ] Demonstrações financeiras e plano de continuidade do fornecedor, inclusive depósito do código-fonte

## Perguntas frequentes

**O fornecedor vê os dados do fundo?** Na conta do fundo, só durante acessos temporários liberados por ele. Na conta do fornecedor, a equipe de operação tem acesso administrativo registrado; CPF e dados bancários ficam cifrados no banco, mas quem administra o cofre de segredos pode chegar às chaves.

**O que acontece no fim do contrato?** O banco pode ser entregue em formato aberto do PostgreSQL. O prazo e a forma de eliminação precisam constar do contrato.

**A plataforma depende de serviços externos?** Em operação, só da nuvem contratada, do diretório do fundo e do registro de versões, consultado nas atualizações.
