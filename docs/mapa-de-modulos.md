# Mapa de módulos: sistema integrado de CRM e ERP

Criado em 11/12/2026, atualizado em 14/12/2026.

## Visão geral

Um sistema integrado de CRM e ERP para o mercado brasileiro reúne cerca de 20 módulos em quatro grupos: base, CRM, ERP e recursos transversais. O público-alvo é o mercado de previdência privada e saúde, vendido como SaaS. Os clientes do SaaS são fundos de pensão (entidades fechadas de previdência complementar, EFPC, reguladas pela Previc), com planos de benefício definido (BD) e de contribuição definida (CD) desde o início. Operadoras de saúde e outras áreas entram depois, aproveitando a mesma base. As tabelas gerais abaixo servem de referência; a seção do segmento define o que de fato entra.

Legenda de prioridade usada nas tabelas:

- **MVP**: indispensável para a primeira versão utilizável em uma empresa real.
- **Fase 2**: amplia o uso diário e reduz trabalho manual; entra logo após o MVP validado.
- **Fase 3**: diferencial, escala ou segmentos específicos; entra conforme a demanda dos clientes.

## Adaptação para operadoras de saúde e entidades de previdência

Operadoras de saúde e entidades de previdência compartilham a camada de relacionamento (CRM, atendimento, portal, cobrança), mas têm núcleos operacionais e reguladores diferentes: ANS para saúde suplementar, Previc para fundos de pensão (EFPC) e SUSEP para previdência aberta (EAPC). Por isso, o produto se organiza em uma camada comum e núcleos verticais. O primeiro núcleo é o de previdência; o de saúde fica registrado abaixo como fase futura.

### Camada comum (atende os dois públicos)

| Módulo | Funcionalidades principais | Prioridade |
| --- | --- | --- |
| Fundação SaaS e segurança | Multiempresa isolada, perfis por função, auditoria de acesso, criptografia, controles de LGPD para dados sensíveis de saúde e financeiros | MVP |
| Cadastro único de pessoas | Beneficiários ou participantes, dependentes, empresas contratantes ou patrocinadoras, corretores | MVP |
| CRM de vendas e adesão | Leads, funil, propostas de adesão, acompanhamento de corretores e comissões de venda | MVP |
| Atendimento e protocolos | Central de atendimento multicanal com número de protocolo, SLA, histórico na ficha do cliente | MVP |
| Ouvidoria | Registro, prazos e relatórios de ouvidoria exigidos pelo regulador | Fase 2 |
| Portal e aplicativo | Segunda via de boleto, extratos, carteirinha digital, solicitações | Fase 2 |
| Cobrança e financeiro | Faturamento de mensalidades ou contribuições, boleto, Pix, débito em conta, inadimplência | MVP |
| Integração com o sistema legado | API e importação de dados do sistema de gestão que o cliente já usa | MVP |
| Relatórios gerenciais | Carteira, adesões, cancelamentos, inadimplência, atendimento | MVP |

### Núcleo de saúde suplementar (fase futura, fora do escopo inicial)

| Módulo | Funcionalidades principais | Prioridade |
| --- | --- | --- |
| Produtos registrados na ANS | Planos com número de registro, segmentação, abrangência, acomodação, coparticipação, tabelas por faixa etária | MVP do núcleo |
| Beneficiários e contratos | Contratos PF, PJ e adesão, carências, cobertura parcial temporária, inclusões e exclusões, reajustes | MVP do núcleo |
| Envio ao SIB | Arquivo mensal de beneficiários para a ANS | MVP do núcleo |
| Rede credenciada | Prestadores, contratos, tabelas de procedimentos (TUSS), credenciamento | Fase 2 |
| Autorizações e regulação | Guias, auditoria médica, controle dos prazos máximos de atendimento | Fase 2 |
| Contas médicas (TISS) | Recebimento de lotes XML TISS, análise, glosas, pagamento a prestadores, reembolso | Fase 2 |
| Demandas NIP | Controle das notificações da ANS e respectivos prazos | Fase 2 |
| Obrigações e provisões | DIOPS, Monitoramento TISS, provisões técnicas, contabilidade no padrão ANS | Fase 3 |

### Núcleo de previdência (EFPC)

| Módulo | Funcionalidades principais | Prioridade |
| --- | --- | --- |
| Planos e regulamentos | Planos BD, CD e CV, patrocinadores e instituidores, regras do regulamento | MVP do núcleo |
| Participantes e assistidos | Cadastro, beneficiários indicados, situação (ativo, autopatrocinado, BPD, assistido) | MVP do núcleo |
| Contribuições e cotas | Arrecadação de contribuições do participante e do patrocinador, conversão em cotas, saldo de conta | MVP do núcleo |
| Extrato e simulador | Extrato do participante, simulação de benefício, escolha de regime tributário | Fase 2 |
| Institutos | Resgate, portabilidade, benefício proporcional diferido, autopatrocínio | Fase 2 |
| Concessão e folha de benefícios | Cálculo e pagamento de aposentadorias e pensões, IR progressivo ou regressivo | Fase 2 |
| Obrigações fiscais e regulatórias | Informe de rendimentos, EFD-Reinf, e-Financeira, relatórios para a Previc | Fase 3 |
| Atuarial e investimentos | Reservas matemáticas, avaliação atuarial, gestão de investimentos (em geral por sistema especializado, integrado) | Fase 3 |

### O que muda nos módulos gerais

- **Saem do escopo**: estoque, compras, PDV, NF-e de mercadoria, NFC-e, CT-e/MDF-e, produção.
- **Fiscal**: limita-se a retenções, informes de rendimentos e eventuais NFS-e de serviços.
- **Regulação**: os nomes de obrigações e normas acima devem ser validados com especialistas do setor antes do desenvolvimento de cada módulo.

## Módulos de base

A base sustenta todos os outros módulos e precisa estar pronta antes deles: sem empresa, usuários e cadastros mestres não há venda nem nota.

| Módulo | Funcionalidades principais | Prioridade |
| --- | --- | --- |
| Empresa e filiais | Dados da empresa (CNPJ, IE, IM, regime tributário), certificado digital A1, filiais, parâmetros gerais | MVP |
| Usuários e autenticação | Login, recuperação de senha, convite de usuários | MVP |
| Perfis e permissões | Papéis (admin, vendedor, financeiro, estoquista), permissão por módulo e ação | MVP (básico) |
| Autenticação em dois fatores e SSO | 2FA, login com Google/Microsoft | Fase 2 |
| Multiempresa (multi-tenant) | Várias empresas isoladas na mesma plataforma, plano de assinatura por empresa | MVP (se for SaaS) |
| Cadastro de pessoas | Clientes, fornecedores e transportadoras em um cadastro único (PF/PJ, CPF/CNPJ, endereço, contatos), consulta de CNPJ e CEP | MVP |
| Cadastro de produtos e serviços | SKU, unidade, NCM, CEST, origem, código de barras (GTIN), preço de custo e venda, categorias | MVP |
| Variantes e kits | Grade (cor/tamanho), kits e composições | Fase 2 |
| Tabelas auxiliares | Condições de pagamento, formas de pagamento, centros de custo, plano de contas, naturezas de operação | MVP |
| Configurações fiscais | Regras de tributação por produto/operação (CFOP, CST/CSOSN, alíquotas) | MVP |

## CRM

O CRM organiza o relacionamento antes e depois da venda. No MVP bastam a ficha do cliente, o funil e as atividades; automação e marketing vêm depois.

| Módulo | Funcionalidades principais | Prioridade |
| --- | --- | --- |
| Ficha 360º do cliente | Histórico de contatos, pedidos, notas, títulos em aberto e anexos em uma única tela | MVP |
| Leads e prospecção | Captura de leads (formulário, importação CSV), qualificação, conversão em cliente | MVP |
| Funil de vendas (pipeline) | Etapas configuráveis em quadro kanban, valor e probabilidade por oportunidade, motivos de perda | MVP |
| Atividades e agenda | Tarefas, ligações, reuniões e lembretes vinculados a cliente ou oportunidade | MVP |
| Propostas e orçamentos | Orçamento com itens do catálogo, PDF, envio por e-mail, conversão em pedido | MVP |
| Metas e comissões | Metas por vendedor/equipe, cálculo de comissão sobre faturado ou recebido | Fase 2 |
| Integração com WhatsApp e e-mail | Histórico de conversas na ficha, modelos de mensagem, envio pelo sistema | Fase 2 |
| Atendimento e pós-venda | Chamados (tickets), SLA, base de conhecimento, pesquisa de satisfação (NPS) | Fase 2 |
| Automação de vendas | Regras automáticas (mover etapa, criar tarefa, enviar mensagem), cadências | Fase 3 |
| Marketing | Segmentação, campanhas de e-mail, landing pages, origem e ROI das campanhas | Fase 3 |
| Portal do cliente | Segunda via de boleto e nota, acompanhamento de pedidos e chamados | Fase 3 |

## ERP

O ERP cobre a operação e o dinheiro. O ponto mais sensível no Brasil é o fiscal: a NF-e já traz os campos de IBS e CBS da reforma tributária desde agosto de 2026, e a CBS substitui PIS/Cofins a partir de 2027 ([O Povo, 03/08/2026](https://www.opovo.com.br/noticias/economia/2026/08/03/emissao-de-notas-fiscais-com-cbs-e-ibs-comeca-nesta-segunda-feira.html)). Por isso, o motor de tributação precisa nascer preparado para os dois modelos.

### Vendas e faturamento

| Módulo | Funcionalidades principais | Prioridade |
| --- | --- | --- |
| Pedidos de venda | Pedido a partir do orçamento, descontos, reserva de estoque, status do pedido | MVP |
| Tabelas de preço | Preço por cliente, região ou quantidade, promoções | Fase 2 |
| Expedição | Separação, conferência, frete, rastreio | Fase 2 |
| PDV / frente de caixa | Venda balcão com NFC-e, TEF/Pix, fechamento de caixa | Fase 3 (MVP se o público for varejo) |
| Devoluções e trocas | Nota de devolução, retorno ao estoque, estorno financeiro | Fase 2 |

### Fiscal

| Módulo | Funcionalidades principais | Prioridade |
| --- | --- | --- |
| NF-e (modelo 55) | Emissão, transmissão à SEFAZ, DANFE, XML, cancelamento, carta de correção, inutilização, contingência | MVP |
| NFS-e | Nota de serviço no padrão nacional ou municipal | MVP (se vender serviços) |
| NFC-e (modelo 65) | Nota ao consumidor no varejo | Fase 3 (junto com PDV) |
| Motor de impostos | ICMS, ICMS-ST, DIFAL, IPI, PIS/Cofins, ISS, IBS e CBS; Simples Nacional, Lucro Presumido e Lucro Real | MVP (Simples Nacional primeiro) |
| Entrada de notas de fornecedor | Importação de XML, manifestação do destinatário, download na SEFAZ | Fase 2 |
| CT-e e MDF-e | Documentos de transporte | Fase 3 |
| Obrigações acessórias | SPED Fiscal (EFD ICMS/IPI), EFD-Contribuições, Sintegra, exportação para o contador | Fase 2 (exportação) / Fase 3 (SPED completo) |

### Estoque e compras

| Módulo | Funcionalidades principais | Prioridade |
| --- | --- | --- |
| Controle de estoque | Saldo por produto, entradas e saídas, ajustes, custo médio, estoque mínimo | MVP |
| Múltiplos depósitos | Saldos por depósito/filial, transferências | Fase 2 |
| Inventário | Contagem, ajuste de diferenças, inventário fiscal (bloco H) | Fase 2 |
| Lotes, validade e número de série | Rastreabilidade, FEFO | Fase 3 |
| Compras | Solicitação, cotação, pedido de compra, recebimento vinculado à nota de entrada | Fase 2 |
| Sugestão de compra | Reposição com base em giro e estoque mínimo | Fase 3 |

### Financeiro e contábil

| Módulo | Funcionalidades principais | Prioridade |
| --- | --- | --- |
| Contas a receber | Títulos gerados pelo faturamento, baixas, juros e multa, inadimplência | MVP |
| Contas a pagar | Títulos de fornecedores e despesas, agendamento, baixas | MVP |
| Caixa e bancos | Contas bancárias, transferências, saldo | MVP |
| Fluxo de caixa | Realizado e projetado por período | MVP |
| Boleto e Pix | Emissão via API bancária, baixa automática, Pix com QR Code | Fase 2 |
| Conciliação bancária | Importação de OFX/CNAB ou Open Finance, conciliação automática | Fase 2 |
| DRE gerencial | Resultado por plano de contas e centro de custo | Fase 2 |
| Cobrança e régua | Lembretes automáticos por e-mail/WhatsApp antes e depois do vencimento | Fase 2 |
| Contabilidade | Lançamentos contábeis, balancete, SPED Contábil (ECD/ECF) | Fase 3 (normalmente fica com o contador) |

### Produção, serviços e pessoas

| Módulo | Funcionalidades principais | Prioridade |
| --- | --- | --- |
| Ordens de serviço | Abertura, técnico responsável, peças e horas, faturamento da OS | Fase 2 (MVP se o público for de serviços) |
| Contratos e recorrência | Assinaturas, faturamento mensal automático, reajuste | Fase 2 |
| Produção (PCP) | Ficha técnica, ordem de produção, consumo de insumos, custo de produção | Fase 3 |
| RH e departamento pessoal | Cadastro de colaboradores, férias, ponto, folha de pagamento, eSocial | Fase 3 (folha costuma ser integrada a sistema especializado) |

## Recursos transversais

Estes recursos atravessam todos os módulos. Auditoria, LGPD e backup entram já no MVP porque são difíceis de acrescentar depois.

| Recurso | Funcionalidades principais | Prioridade |
| --- | --- | --- |
| Painel inicial (dashboard) | Vendas do mês, funil, contas a receber e a pagar, estoque crítico | MVP |
| Relatórios operacionais | Vendas por período/vendedor/produto, posição de estoque, títulos em aberto, exportação em Excel e PDF | MVP |
| Relatórios analíticos (BI) | Gerador de relatórios, curva ABC, indicadores personalizados | Fase 3 |
| Auditoria | Registro de quem alterou o quê e quando nos dados críticos | MVP |
| LGPD | Consentimento, base legal, exportação e anonimização de dados pessoais | MVP (básico) |
| Importação de dados | Planilhas de clientes, produtos e saldos para migrar de outro sistema | MVP |
| Notificações | Alertas no sistema e por e-mail (tarefa vencendo, título atrasado, estoque mínimo) | Fase 2 |
| API pública e webhooks | Integração com sistemas de terceiros | Fase 2 |
| Integrações prontas | E-commerce (Shopify, Nuvemshop), marketplaces (Mercado Livre, Shopee), bancos, gateways de pagamento, transportadoras | Fase 2 / Fase 3 |
| Aplicativo móvel | Consulta e operação de vendas em campo | Fase 3 |
| Infraestrutura | Hospedagem em nuvem, backup diário, monitoramento, ambiente de homologação da SEFAZ | MVP |

### Fontes

- [Emissão de notas fiscais com CBS e IBS começa nesta segunda-feira (O Povo, 03/08/2026)](https://www.opovo.com.br/noticias/economia/2026/08/03/emissao-de-notas-fiscais-com-cbs-e-ibs-comeca-nesta-segunda-feira.html)

## Ordem inicial proposta

A recomendação é entrar pelo CRM e pela camada comum, integrada ao sistema de gestão que a operadora ou entidade já usa, e só depois construir um núcleo vertical. Substituir o núcleo de uma operadora ou de um fundo de pensão exige anos de desenvolvimento e validação regulatória; a camada de relacionamento entrega valor em meses e abre a porta para o núcleo.

1. **Fundação SaaS e segurança**: multiempresa, perfis, auditoria, criptografia e LGPD para dados sensíveis.
2. **Cadastro único e integração**: pessoas, contratos e planos importados do sistema legado por API ou arquivo.
3. **CRM de vendas e adesão**: leads, funil, propostas, corretores.
4. **Atendimento com protocolo**: central multicanal, SLA, ficha 360º do beneficiário ou participante.
5. **Cobrança**: mensalidades ou contribuições, boleto, Pix, régua de inadimplência.
6. **Núcleo de previdência**: planos e regulamentos, participantes e assistidos, contribuições e cotas.

Depois do MVP, a Fase 2 traz portal e aplicativo, ouvidoria, extrato e simulador, institutos (resgate e portabilidade) e folha de benefícios. A expansão para saúde e outras áreas vem depois, reaproveitando a camada comum.

## Etapa 1 detalhada: fundação SaaS para fundos de pensão

A etapa 1 entrega a base sobre a qual todos os módulos rodam: isolamento entre fundos, a estrutura entidade, plano e patrocinador, acesso por perfil, auditoria e LGPD. Ela ainda não traz funcionalidade visível ao participante, mas fixa o modelo de dados que precisa suportar planos BD e CD desde o primeiro dia. Como os primeiros clientes serão fundos grandes, como Funcef e Centrus, cada fundo roda em ambiente dedicado e a etapa inclui o preparo para auditorias de segurança rigorosas.

### Estrutura de dados que a base precisa suportar

1. **Entidade (EFPC)**: o fundo de pensão, cliente do SaaS, com CNPJ e dados de registro na Previc.
   1. **Planos de benefícios**: cada um com CNPB, modalidade (BD, CD ou CV), situação (ativo, fechado a novas adesões, em extinção) e regulamento com vigência, pois as regras mudam ao longo do tempo.
      1. **Patrocinadores e instituidores**: empresas ou associações vinculadas a cada plano.
         1. **Participantes e assistidos**: uma mesma pessoa pode estar em mais de um plano ou patrocinador, com situação própria em cada um.

### Entregas da etapa 1

| Entrega | O que inclui | Critério de pronto |
| --- | --- | --- |
| Isolamento entre entidades | Ambiente dedicado por fundo, com infraestrutura, banco de dados e chaves de criptografia próprios, todos criados a partir do mesmo código e de infraestrutura como código | Ambiente de um novo fundo criado de forma automatizada, sem compartilhar banco nem chaves com outro fundo |
| Estrutura entidade, plano e patrocinador | Cadastros da hierarquia acima, modalidade BD/CD/CV, vigência de regulamento | Um fundo de teste com um plano BD e um CD cadastrados |
| Usuários e autenticação | Login próprio e SSO com o diretório da entidade (SAML ou OpenID Connect), 2FA obrigatório para a equipe interna | Login via SSO e 2FA funcionando em homologação |
| Perfis e permissões | Administrador, atendimento, cadastro, arrecadação, gestor, auditor (somente leitura), RH do patrocinador; permissão por plano e por patrocinador | RH de um patrocinador enxerga apenas seus empregados |
| Auditoria | Registro imutável de consultas e alterações de dados pessoais e financeiros, com retenção configurável | Toda consulta a CPF ou dado bancário gera registro |
| LGPD | Inventário de dados e bases legais, atendimento a pedidos do titular, mascaramento de CPF e dados bancários, criptografia em repouso e em trânsito | Relatório de dados de um participante gerado pelo sistema |
| Segurança cibernética | Política de segurança alinhada às exigências aplicáveis às EFPC, teste de intrusão, plano de continuidade, backup diário | Teste de intrusão sem falhas críticas abertas |
| Infraestrutura | Nuvem com dados armazenados no Brasil, ambientes de desenvolvimento, homologação e produção, monitoramento | Implantação automatizada nos três ambientes |
| Base de integração | Padrão de API e de importação de arquivos, preparado para a etapa 2 | Importação de um arquivo de participantes de teste |

### Requisitos adicionais para fundos grandes

Fundos grandes avaliam o fornecedor antes de contratar. Estes itens entram na etapa 1 porque sem eles a venda não avança.

- **Pacote de due diligence**: política de segurança da informação, relatório de teste de intrusão independente, plano de continuidade e recuperação de desastres com metas de RPO e RTO, matriz de controles.
- **Certificações**: ISO/IEC 27001 e relatório SOC 2 tipo II costumam ser pedidos. Levam meses, então o planejamento começa junto com o desenvolvimento.
- **Chaves de criptografia**: chaves separadas por fundo, com a opção de o próprio fundo controlar as chaves (BYOK).
- **Acesso e monitoramento**: SSO obrigatório com o diretório corporativo do fundo e envio dos registros de acesso para a ferramenta de monitoramento de segurança do fundo (SIEM).
- **Opções de implantação**: as duas opções serão oferecidas: ambiente dedicado operado na nuvem do fornecedor, ou implantado na conta de nuvem do próprio fundo. Para isso, a infraestrutura como código precisa rodar em contas de terceiros, com acesso do fornecedor restrito e auditável, e o pacote de implantação precisa ser versionado e homologado pelo fundo. A escolha do provedor de nuvem (por exemplo, AWS, Azure ou Google Cloud) deve considerar quais provedores os fundos-alvo já usam.
- **Contrato**: acordo de tratamento de dados conforme a LGPD, com o fornecedor como operador; SLA de disponibilidade; direito de auditoria pelo fundo.
- **Gestão de mudanças**: homologação pelo fundo e janelas de mudança acordadas antes de cada versão em produção.

### Fora da etapa 1

As regras de cálculo de BD e CD, contribuições, cotas e benefícios ficam para a etapa 6. A etapa 1 apenas garante que o modelo de dados comporte as duas modalidades sem retrabalho.

### Pontos de atenção

- **Porte dos primeiros clientes**: o foco em fundos grandes aumenta o tamanho da etapa 1 e o ciclo de venda. Ter um fundo piloto envolvido desde o início reduz o risco de construir requisitos que a área de segurança dele não aceite. A arquitetura de ambiente dedicado também permite atender fundos menores depois, sem mudança de código.
- **Normas**: as exigências de segurança cibernética e de prestação de informações à Previc devem ser validadas com um especialista em EFPC antes de fechar o escopo.

## Decisões registradas e escopo da etapa 1

O escopo da etapa 1 está fechado: as entregas e os requisitos descritos na seção "Etapa 1 detalhada", com as definições abaixo. Ficam em aberto apenas prazo, equipe e orçamento.

| Tema | Decisão | Data |
| --- | --- | --- |
| Segmento | Fundos de pensão (EFPC, reguladas pela Previc); saúde e outras áreas em fases futuras | 11/12/2026 |
| Modalidades de plano | Benefício definido (BD) e contribuição definida (CD) desde o início; CV comportado pelo modelo | 11/12/2026 |
| Primeiros clientes | Fundos grandes, como Funcef e Centrus, com ambiente dedicado e auditoria de segurança rigorosa | 11/12/2026 |
| Implantação | Duas opções: nuvem do fornecedor ou conta de nuvem do próprio fundo | 14/12/2026 |
| Provedores de nuvem | AWS e Azure no início, ambos com região em São Paulo; Google Cloud depois, sob demanda | 14/12/2026 |
| Sistema atual do fundo | Integrar primeiro (CRM, portal do participante, atendimento); substituir o núcleo por etapas, módulo por módulo | 14/12/2026 |
| Validação de regras | Buscar ao menos um fundo piloto ou consultor especialista em EFPC e Previc antes de definir as regras de cálculo | 14/12/2026 |
| Tecnologia | Backend em Java/Spring ou .NET, frontend em React, banco PostgreSQL | 14/12/2026 |

Pendências:

- [ ] Escolher entre Java/Spring e .NET para o backend.
- [ ] Definir orçamento, prazo e composição da equipe.
- [ ] Identificar o fundo piloto ou consultor especialista.
