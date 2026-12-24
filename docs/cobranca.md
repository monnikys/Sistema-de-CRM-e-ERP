# Cobrança de contribuições

Emite e acompanha as contribuições pagas diretamente ao fundo, por participantes e por patrocinadores. É o módulo "Cobrança e financeiro" do [mapa de módulos](mapa-de-modulos.md), aplicado a fundos de pensão, com planos BD e CD.

## Recorte adotado

| Item do mapa | Situação |
| --- | --- |
| Faturamento de contribuições | Valor mensal programado por participante, geração mensal por plano e cobrança avulsa, inclusive do patrocinador |
| Inadimplência | Encargos calculados por dia, atrasos por faixa, lista de devedores, notificação e prazo para regularizar |
| Boleto, Pix e débito em conta | O recebimento é **registrado à mão**, com o meio usado. A emissão e a baixa automática dependem do banco e do convênio de cobrança do fundo |
| Conversão em cotas e saldo de conta | **Fora desta versão**: pertence ao núcleo de previdência |
| Contas a pagar, fluxo de caixa e contabilidade | **Fora desta versão** |

Quem costuma pagar diretamente ao fundo é o autopatrocinado, o participante em BPD, quando há custeio a pagar, e o patrocinador, que repassa o que descontou em folha e a parte dele. O desconto em folha de cada empregado não é tratado aqui.

## Como funciona

1. O gestor define a **regra de cada plano**: vencimento, multa, juros, dias até a notificação e prazo para regularizar. Não há valores padrão, pois quem os define é o regulamento. Sem regra, o plano não emite cobranças.
2. Na ficha do participante, programa-se o **valor mensal**, dividido em contribuição do participante, contribuição patronal, contribuição extraordinária e custeio administrativo. A divisão fica guardada para o núcleo de previdência.
3. Todo mês, o gestor **gera as cobranças** do plano: confere a quantidade e o total e só então confirma. A geração pode ser repetida, pois só emite o que falta. Quem foi desligado não é cobrado, e uma cobrança cancelada não é refeita.
4. A cobrança do **patrocinador** e outras avulsas são emitidas uma a uma, porque o valor muda a cada mês.
5. O gestor registra os **recebimentos**, totais ou parciais. Um lançamento errado é estornado, com motivo, e continua visível.
6. Em caso de atraso, a equipe registra contatos e a **notificação** enviada, que abre o prazo para regularizar. A plataforma aponta os prazos vencidos, mas não cancela inscrições.

## Cálculo do atraso

- Vencimento em fim de semana ou feriado nacional pode ser pago no dia útil seguinte, sem encargos. Feriados estaduais e municipais não são considerados.
- Depois desse limite, a multa incide uma vez sobre o valor não pago, e os juros simples contam por dia, com mês de 30 dias, desde o vencimento original.
- Um pagamento parcial cobre primeiro os juros, depois a multa e, por fim, o valor cobrado.
- A correção pelo índice ou pela cota do plano é **calculada pelo fundo** e informada na cobrança vencida, antes do primeiro recebimento. Ela entra na base da multa e dos juros.
- Mudanças na regra não alteram as cobranças já emitidas.
- Um valor acima do devido na data do pagamento é recusado. A diferença deve ser tratada com quem pagou.

Exemplo: R$ 1.000,00, com multa de 2% e juros de 1% ao mês, pagos 30 dias depois do vencimento, somam R$ 1.030,00.

## Acesso, auditoria e LGPD

- Administrador e gestor emitem, recebem, estornam, notificam e cancelam. O atendente consulta e registra contatos. Regras e geração mensal exigem acesso a todos os planos.
- O RH do patrocinador não tem acesso, para que o empregador não veja débitos dos participantes.
- Vale a restrição por plano e patrocinador. Consultas e alterações ficam na trilha de auditoria, sem os valores das cobranças.
- O banco impede que a aplicação apague ou altere recebimentos, exceto para marcar o estorno, e que mude o histórico.
- O relatório do titular inclui as cobranças da pessoa. As do patrocinador não entram.
- Cada fundo deve incluir este tratamento no inventário, com a base legal e o prazo de guarda.

## Referências consideradas

A validar pelo jurídico do fundo antes do uso real:

- [Modelo de regulamento de plano CD da Previc](https://www.gov.br/previc/pt-br/licenciamento-e-habilitacao/entidades-planos-e-patrocinadores/modelo-de-convenio-termo-de-adesao/modelo-de-regulamento-cd-05.pdf), arts. 10 e 17: recolhimento no mês seguinte ao da competência, atualização pela cota, multa de 2% e notificação com 30 dias para regularizar antes do cancelamento da inscrição.
- [Resolução CNPC 50/2022](https://www.gov.br/previdencia/pt-br/acesso-a-informacao/participacao-social/conselhos-e-orgaos-colegiados/conselho-nacional-de-previdencia-complementar/ementario-de-normas-do-conselho/resolucoes-cnpc/resolucao-no-50-de-2022.pdf), arts. 5º, 23 e 26: custeio durante o BPD e contribuições do autopatrocinado.
- [Lei Complementar 109/2001](https://planalto.gov.br/ccivil_03/leis/lcp/lcp109.htm), arts. 19 e 75: contribuições normais e extraordinárias, e prescrição em cinco anos.
- [Lei 7.089/1983](https://planalto.gov.br/ccivil_03/leis/l7089.htm) e [decisão do STJ no REsp 1.954.924](https://www.migalhas.com.br/quentes/360514/stj-fixa-incidencia-de-juros-sobre-divida-vencida-em-dia-nao-util): pagamento no dia útil seguinte e juros desde o vencimento original.
- Código Civil, art. 354: o pagamento cobre primeiro os juros. A posição da multa, entre os juros e o valor cobrado, é uma escolha desta versão.

## O que depende de definição do fundo

- Banco e convênio de cobrança, para emitir boleto registrado e Pix com vencimento, autorizar o débito em conta e dar baixa automática pelo arquivo de retorno.
- Percentuais, vencimentos e prazos de cada regulamento, e quem calcula a correção.
- Se quem emite a cobrança pode também registrar o recebimento. Hoje pode, com registro na auditoria.
- Perfil próprio de arrecadação, previsto no mapa. Por enquanto, essas tarefas são do gestor.

## O que ainda não existe

- Envio de avisos e notificações pela plataforma.
- Importação de recebimentos ou de valores mensais por arquivo.
- Dispensa de encargos, parcelamento, crédito e devolução de valor pago a mais.
