# CRM de adesão

Acompanha quem pode aderir a um plano, do primeiro contato à inscrição. É o módulo "CRM de vendas e adesão" do [mapa de módulos](mapa-de-modulos.md), adaptado aos fundos de pensão.

## Recorte adotado

Em um fundo de pensão, o público é formado por empregados dos patrocinadores e associados dos instituidores. Por isso:

| Item do mapa | Situação |
| --- | --- |
| Leads | Viraram **oportunidades**: pessoa, plano, patrocinador, origem e responsável |
| Funil | Etapas fixas: nova, contatada, interessada, em proposta, aderiu e perdida (com motivo) |
| Atividades e agenda | Contatos feitos e agendados, com destaque para os atrasados |
| Propostas de adesão | Preenchimento, envio, análise por outra pessoa e inscrição automática no cadastro |
| Corretores e comissões | **Fora desta versão**: os clientes da plataforma são as próprias entidades |

## Fluxo da proposta

1. A equipe preenche CPF, nascimento e matrícula. Em planos CD e CV, também pode informar o percentual de contribuição e o regime tributário.
2. A pessoa assina fora da plataforma. No envio, a equipe informa a data da assinatura e confirma a entrega do regulamento e do material explicativo. A plataforma grava qual regulamento estava em vigor nessa data.
3. Um gestor ou administrador, diferente de quem enviou, aprova, devolve para correção ou recusa.
4. A aprovação cadastra o participante, ou localiza o cadastro pelo CPF, e cria a inscrição como ativa.

Regras aplicadas:

- O plano precisa estar aberto a novas adesões e ter convênio em vigor com o patrocinador.
- Cada CPF só pode ter uma proposta em andamento por plano e patrocinador.
- Se o CPF já existir com outra data de nascimento, a aprovação é barrada para conferência. Nome e contatos já cadastrados não são substituídos.
- A data de inscrição fica entre a assinatura e o dia da aprovação.
- Quem já teve inscrição no mesmo plano e patrocinador, mesmo desligado, não pode ser inscrito de novo por aqui.
- Uma oportunidade perdida pode ser reaberta, exceto se a pessoa pediu para não ser contatada.

## Acesso, auditoria e LGPD

- Usam o módulo os perfis administrador, gestor e atendente, com a restrição por plano e patrocinador. O RH do patrocinador não tem acesso, para que o empregador não veja quem recusou o plano.
- Consultas e alterações ficam na trilha de auditoria, sem valores de dados pessoais. O CPF só é pedido na proposta, é cifrado no banco e aparece mascarado.
- O relatório do titular inclui os processos de adesão que tenham proposta com o CPF da pessoa. Quem nunca chegou à proposta não aparece nele; localize-o pelo nome, na tela Adesão.
- Cada fundo deve incluir este tratamento no inventário, com a base legal e o prazo de guarda definidos pelo encarregado e pelo jurídico.

## Referências consideradas

A validar pelo jurídico do fundo antes do uso real:

- [Lei Complementar 109/2001, art. 10](https://www.planalto.gov.br/ccivil_03/leis/lcp/lcp109.htm): documentos oferecidos a quem pretende aderir e entregues na inscrição.
- [Lei 11.053/2004](https://www.planalto.gov.br/ccivil_03/_ato2004-2006/2004/lei/l11053.htm) e [Lei 14.803/2024](https://www.planalto.gov.br/ccivil_03/_ato2023-2026/2024/Lei/L14803.htm): escolha do regime tributário em planos CD e CV, até o benefício ou o primeiro resgate.
- [Resolução CNPC 60/2024](https://www.gov.br/previdencia/pt-br/assuntos/previdencia-complementar/mais-informacoes/perguntas-e-respostas-sobre-inscricao-automatica): inscrição convencional e automática. A Resolução CNPC 63/2025 ainda precisa ser analisada.

## O que ainda não existe

- **Inscrição automática** pelo patrocinador, com comunicação em até 60 dias e desistência em até 120 dias.
- Importação de listas de elegíveis por arquivo.
- Assinatura eletrônica, proposta em PDF, anexos e envio de e-mail ou mensagem pela plataforma.
- Etapas configuráveis e metas.
- Anonimização de quem não aderiu, que depende do prazo de guarda de cada fundo.
