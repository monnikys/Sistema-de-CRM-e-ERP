# Atendimento com protocolo

Registra pedidos e manifestações de participantes, assistidos e outras pessoas, com número de protocolo, prazo e histórico. É o módulo "Atendimento e protocolos" do [mapa de módulos](mapa-de-modulos.md).

## Recorte adotado

| Item do mapa | Situação |
| --- | --- |
| Número de protocolo | Gerado no registro, com o ano e um número sequencial, como 2026.000123 |
| Central multicanal | A equipe informa o canal: telefone, e-mail, mensagem, presencial, site ou carta. A plataforma ainda não recebe pedidos sozinha |
| SLA | Prazo em dias corridos por assunto, com indicadores de atraso |
| Histórico na ficha | Seção Atendimentos no cadastro do participante |
| Ouvidoria e portal do participante | **Fora desta versão**: estão na Fase 2 do mapa |

## Como funciona

1. A equipe localiza o participante ou registra uma pessoa sem cadastro, como um familiar. Se outra pessoa fizer o pedido, ela é informada como representante.
2. O registro traz tipo, assunto, canal, data de recebimento e descrição. Se tudo foi resolvido no próprio contato, o atendimento já nasce concluído.
3. Durante o tratamento, a equipe registra contatos e anotações, encaminha a outro responsável, corrige a classificação ou marca que aguarda a pessoa.
4. A conclusão exige a resposta dada e o resultado: atendido, negado ou cancelado.
5. Um atendimento concluído pode ser reaberto, por exemplo em um pedido de reconsideração. O protocolo é mantido, e um novo prazo começa na data da reabertura.

O histórico só aceita inclusões: a aplicação não tem permissão no banco para alterá-lo ou apagá-lo.

## Prazos

- Cada assunto tem um prazo, ajustado pelo gestor ou administrador em **Assuntos e prazos**. A lista inicial, com prazos de 5 e 10 dias, é uma sugestão a ser revista por cada fundo. Mudanças valem só para os próximos registros.
- O prazo conta da data de recebimento, em dias corridos, e **não para** enquanto se aguarda a pessoa.
- Um **pedido de informação** nunca passa de 30 dias, mesmo que o assunto tenha prazo maior ou que o gestor tente prorrogar.
- Só gestor e administrador alteram o prazo de um atendimento, com motivo.
- O indicador "concluídos no prazo" considera a última conclusão de cada atendimento.

## Acesso, auditoria e LGPD

- Usam o módulo os perfis administrador, gestor e atendente, com a restrição por plano e patrocinador. O RH do patrocinador não tem acesso, para que o empregador não veja pedidos e reclamações dos empregados.
- Um atendimento sem plano, de assunto geral ou de pessoa sem cadastro, só é visto e registrado por quem não tem acesso restrito.
- Consultas e alterações ficam na trilha de auditoria, sem o conteúdo do atendimento.
- O relatório do titular inclui todos os atendimentos da pessoa, inclusive as anotações internas. Os de quem não tem cadastro não aparecem nele; localize-os pelo nome.
- Pedidos do titular sobre os próprios dados (art. 18 da LGPD) continuam na tela Privacidade. Se um deles chegar pelo atendimento, encaminhe-o a um administrador, que pode registrá-lo lá.
- Cada fundo deve incluir este tratamento no inventário, com a base legal e o prazo de guarda.

## Referências consideradas

A validar pelo jurídico do fundo antes do uso real:

- [Resolução CNPC 32/2019](https://www.legisweb.com.br/legislacao/?id=389054), arts. 9 a 12 e 18: resposta a pedidos de informação em até 30 dias da formalização, negativa com motivo, pedido de reconsideração e representação do participante.
- [Guia Previc de Melhores Práticas em Ouvidoria](https://www.gov.br/previc/pt-br/publicacoes/guias-de-melhores-praticas/guia-previc-melhores-praticas-em-ouvidoria-2023-1/@@display-file/file): protocolo gerado automaticamente e tipos de manifestação. O guia inclui a denúncia, que ficou para o módulo de ouvidoria por exigir sigilo próprio.
- [Guia Previc de Melhores Práticas em Comunicação, 2026](https://www.gov.br/previc/pt-br/publicacoes/guias-de-melhores-praticas/guia-previc-melhores-praticas-em-comunicacao-2026.pdf/@@display-file/file): segundo o guia, a Resolução Previc 26/2025 trata de canais de atendimento, cumprimento de prazos e ouvidoria. O texto da resolução ainda precisa ser analisado.

## O que ainda não existe

- Recebimento automático por e-mail, site ou mensagem, e envio do protocolo e da resposta pela plataforma.
- Anexos.
- Equipes ou áreas: o responsável é um usuário, e a plataforma não confere se o nome informado existe.
- Avisos de vencimento, pesquisa de satisfação e respostas prontas.
