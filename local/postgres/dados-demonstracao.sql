-- Fundo fictício para desenvolvimento: um plano BD fechado, um plano CD ativo, dois
-- patrocinadores, três participantes, quatro oportunidades de adesão, quatro atendimentos, quatro
-- cobranças e o inventário de tratamentos.
-- Os CPFs (529.982.247-25, 111.444.777-35 e 123.456.789-09) estão cifrados com as chaves locais.
-- Todos os nomes e números são inventados. Use apenas em um banco local vazio (veja LEIAME.md).
BEGIN;

INSERT INTO entidade (id, cnpj, razao_social, sigla, versao) VALUES
    ('00000000-0000-4000-8000-000000000001', '11222333000181', 'Fundo de Pensão Exemplo', 'FPE', 0);

INSERT INTO patrocinador (id, cnpj, razao_social, tipo, versao) VALUES
    ('00000000-0000-4000-8000-000000000011', '12ABC34501DE35', 'Empresa Patrocinadora Exemplo', 'PATROCINADOR', 0),
    ('00000000-0000-4000-8000-000000000012', '11444777000161', 'Segunda Patrocinadora Exemplo', 'PATROCINADOR', 0);

INSERT INTO plano (id, cnpb, nome, modalidade, situacao, data_inicio, data_fechamento, versao) VALUES
    ('00000000-0000-4000-8000-000000000021', '1990000111', 'Plano BD Exemplo', 'BD',
     'FECHADO_A_NOVAS_ADESOES', '1990-01-01', '2005-12-31', 0),
    ('00000000-0000-4000-8000-000000000022', '2006000222', 'Plano CD Exemplo', 'CD',
     'ATIVO', '2006-01-01', NULL, 0);

INSERT INTO regulamento (id, plano_id, identificacao, inicio_vigencia) VALUES
    ('00000000-0000-4000-8000-000000000031', '00000000-0000-4000-8000-000000000021', 'Regulamento original', '1990-01-01'),
    ('00000000-0000-4000-8000-000000000032', '00000000-0000-4000-8000-000000000021', 'Alteração de 2020', '2020-01-01'),
    ('00000000-0000-4000-8000-000000000033', '00000000-0000-4000-8000-000000000022', 'Regulamento original', '2006-01-01');

INSERT INTO convenio_adesao (id, plano_id, patrocinador_id, data_inicio) VALUES
    ('00000000-0000-4000-8000-000000000041', '00000000-0000-4000-8000-000000000021', '00000000-0000-4000-8000-000000000011', '1990-01-01'),
    ('00000000-0000-4000-8000-000000000042', '00000000-0000-4000-8000-000000000022', '00000000-0000-4000-8000-000000000011', '2006-01-01'),
    ('00000000-0000-4000-8000-000000000043', '00000000-0000-4000-8000-000000000022', '00000000-0000-4000-8000-000000000012', '2006-01-01');

INSERT INTO pessoa (id, cpf_cifrado, cpf_indice, nome, data_nascimento, versao) VALUES
    ('00000000-0000-4000-8000-000000000051', 'local1:W4eQwW+YJ4W1v+dqiKdgrwa+eMvHiBFeHFP+GlwfH9Vxg7ZGgDkn',
     '14bb0cd138c1eaefa8c1da0f90b39f84a83a2242d24a3e357cc5afd3717aaffc', 'Participante Fictícia Um', '1950-05-10', 0),
    ('00000000-0000-4000-8000-000000000052', 'local1:sYVLCmZVfKHogeQbttHGha0ayJ/sPU5jnb4bg2dSWVE+Vp/gInel',
     'd27c5141dea401844734f0353f0d9d27d51f66bd56b91dfee3af55ccae233547', 'Participante Fictício Dois', '1985-08-20', 0),
    ('00000000-0000-4000-8000-000000000053', 'local1:btSvC5ycZbp22UtVI8QPDgdAaPYqsHtIyJWkVVqFKcdlDvmWNCaU',
     '566e151fbe441fd8c091acaeb535e3fe0a4a294fa99b3231c187d6e9313d801e', 'Participante Fictícia Três', '1990-02-15', 0);

INSERT INTO inscricao (id, pessoa_id, plano_id, patrocinador_id, matricula, situacao, data_inscricao) VALUES
    ('00000000-0000-4000-8000-000000000061', '00000000-0000-4000-8000-000000000051', '00000000-0000-4000-8000-000000000021', '00000000-0000-4000-8000-000000000011', '1001', 'ASSISTIDO', '1995-03-01'),
    ('00000000-0000-4000-8000-000000000062', '00000000-0000-4000-8000-000000000051', '00000000-0000-4000-8000-000000000022', '00000000-0000-4000-8000-000000000011', '1001', 'ATIVO', '2010-03-01'),
    ('00000000-0000-4000-8000-000000000063', '00000000-0000-4000-8000-000000000052', '00000000-0000-4000-8000-000000000022', '00000000-0000-4000-8000-000000000011', '2002', 'ATIVO', '2012-07-01'),
    ('00000000-0000-4000-8000-000000000064', '00000000-0000-4000-8000-000000000053', '00000000-0000-4000-8000-000000000022', '00000000-0000-4000-8000-000000000012', '3003', 'AUTOPATROCINADO', '2015-04-01');

-- O usuário rh.teste só vê os participantes da segunda patrocinadora.
INSERT INTO autorizacao_acesso (id, login, patrocinador_id) VALUES
    ('00000000-0000-4000-8000-000000000071', 'rh.teste', '00000000-0000-4000-8000-000000000012');

-- Exemplos para mostrar o inventário; cada fundo deve definir os seus com o encarregado e o jurídico.
INSERT INTO tratamento_dados (id, finalidade, dados, origem, base_legal, compartilhamento, prazo_guarda, versao) VALUES
    ('00000000-0000-4000-8000-000000000081', 'Administração do plano de benefícios (exemplo)',
     'Nome, CPF, nascimento, contato, matrícula e inscrições em planos', 'Patrocinador e o próprio titular',
     'EXECUCAO_DE_CONTRATO', 'Patrocinador do plano', 'A definir pelo fundo', 0),
    ('00000000-0000-4000-8000-000000000082', 'Pagamento de benefícios (exemplo)', 'Banco, agência e conta', 'O próprio titular',
     'EXECUCAO_DE_CONTRATO', 'Banco pagador', 'A definir pelo fundo', 0);

-- Funil de adesão ao plano CD. A primeira pessoa está com o contato atrasado.
INSERT INTO oportunidade (id, nome, email, telefone, plano_id, patrocinador_id, origem, etapa, motivo_perda,
                          responsavel, criada_em, atualizada_em, versao)
SELECT ('00000000-0000-4000-8000-00000000009' || numero)::uuid, nome, email, telefone,
       '00000000-0000-4000-8000-000000000022', '00000000-0000-4000-8000-000000000011', origem, etapa, motivo,
       'atendente.teste', now() - interval '10 days', now() - numero * interval '1 day', 0
FROM (VALUES
    (1, 'Interessada Fictícia Um', 'um@exemplo.com.br', '(61) 5555-0001', 'INDICACAO_DO_PATROCINADOR', 'NOVA', NULL),
    (2, 'Interessado Fictício Dois', 'dois@exemplo.com.br', NULL, 'EVENTO', 'CONTATADA', NULL),
    (3, 'Interessada Fictícia Três', NULL, '(61) 5555-0003', 'INICIATIVA_PROPRIA', 'INTERESSADA', NULL),
    (4, 'Interessado Fictício Quatro', 'quatro@exemplo.com.br', NULL, 'CAMPANHA', 'PERDIDA', 'POSSUI_OUTRO_PLANO')
) AS exemplo (numero, nome, email, telefone, origem, etapa, motivo);

INSERT INTO atividade (id, oportunidade_id, tipo, descricao, data, criada_por) VALUES
    ('00000000-0000-4000-8000-0000000000a1', '00000000-0000-4000-8000-000000000091', 'LIGACAO',
     'Apresentar o plano', current_date - 2, 'atendente.teste'),
    ('00000000-0000-4000-8000-0000000000a2', '00000000-0000-4000-8000-000000000093', 'REUNIAO',
     'Tirar dúvidas sobre a contribuição', current_date + 3, 'atendente.teste');

INSERT INTO tratamento_dados (id, finalidade, dados, origem, base_legal, compartilhamento, prazo_guarda, versao) VALUES
    ('00000000-0000-4000-8000-000000000083', 'Oferta de adesão ao plano (exemplo)',
     'Nome, contato, histórico de conversas e proposta de adesão', 'Patrocinador e o próprio titular',
     'LEGITIMO_INTERESSE', NULL, 'A definir pelo fundo', 0);

-- Atendimentos: um atrasado, um pedido de informação, um de pessoa sem cadastro e um concluído.
INSERT INTO atendimento (id, protocolo, pessoa_id, nome, telefone, plano_id, patrocinador_id, tipo, canal, assunto_id,
                         descricao, situacao, responsavel, recebido_em, prazo_desde, prazo, resultado, resposta,
                         data_conclusao, criado_por, criado_em, atualizado_em, versao)
SELECT ('00000000-0000-4000-8000-0000000000b' || numero)::uuid,
       to_char(now(), 'YYYY') || '.' || lpad(nextval('atendimento_numero')::text, 6, '0'), pessoa::uuid, exemplo.nome,
       '(61) 5555-000' || numero, plano::uuid, patrocinador::uuid, tipo, canal, assunto.id, descricao, situacao,
       'atendente.teste', current_date - dias, current_date - dias, current_date - dias + assunto.prazo_dias, resultado,
       resposta, conclusao, 'atendente.teste', now() - dias * interval '1 day', now() - dias * interval '1 day', 0
FROM (VALUES
    (1, '00000000-0000-4000-8000-000000000051', 'Participante Fictícia Um', '00000000-0000-4000-8000-000000000021',
     '00000000-0000-4000-8000-000000000011', 'RECLAMACAO', 'TELEFONE', 'Aposentadoria e benefícios',
     'Não recebeu o demonstrativo de pagamento.', 'ABERTO', 12, NULL, NULL, NULL::date),
    (2, '00000000-0000-4000-8000-000000000052', 'Participante Fictício Dois', '00000000-0000-4000-8000-000000000022',
     '00000000-0000-4000-8000-000000000011', 'INFORMACAO', 'EMAIL', 'Resgate, portabilidade, BPD e autopatrocínio',
     'Quer saber o valor de resgate.', 'AGUARDANDO', 2, NULL, NULL, NULL),
    (3, NULL, 'Familiar Fictício', NULL, NULL, 'SOLICITACAO', 'PRESENCIAL', 'Outros assuntos',
     'Pediu orientação sobre pensão por morte.', 'ABERTO', 1, NULL, NULL, NULL),
    (4, '00000000-0000-4000-8000-000000000053', 'Participante Fictícia Três', '00000000-0000-4000-8000-000000000022',
     '00000000-0000-4000-8000-000000000012', 'SOLICITACAO', 'SITE', 'Extrato e saldo',
     'Pediu o extrato do ano anterior.', 'CONCLUIDO', 6, 'ATENDIDO', 'Extrato enviado por e-mail.', current_date - 3)
) AS exemplo (numero, pessoa, nome, plano, patrocinador, tipo, canal, assunto, descricao, situacao, dias, resultado,
              resposta, conclusao)
JOIN assunto_atendimento assunto ON assunto.nome = exemplo.assunto
ORDER BY numero;

INSERT INTO andamento_atendimento (id, atendimento_id, ordem, tipo, descricao, autor, momento) VALUES
    ('00000000-0000-4000-8000-0000000000c1', '00000000-0000-4000-8000-0000000000b2', 1, 'ESPERA',
     'Falta a data de desligamento do patrocinador.', 'atendente.teste', now() - interval '1 day'),
    ('00000000-0000-4000-8000-0000000000c2', '00000000-0000-4000-8000-0000000000b4', 1, 'CONCLUSAO',
     'Extrato enviado por e-mail.', 'atendente.teste', now() - interval '3 days');

INSERT INTO tratamento_dados (id, finalidade, dados, origem, base_legal, compartilhamento, prazo_guarda, versao) VALUES
    ('00000000-0000-4000-8000-000000000084', 'Atendimento a participantes (exemplo)',
     'Nome, contato, pedido, histórico e resposta', 'O próprio titular ou seu representante',
     'OBRIGACAO_LEGAL', NULL, 'A definir pelo fundo', 0);

-- Cobrança: regra dos dois planos, com percentuais de exemplo, e uma cobrança mensal programada.
INSERT INTO regra_cobranca (plano_id, dia_vencimento, mes_seguinte, multa_percentual, juros_mensal, dias_notificacao,
                            dias_regularizacao, versao) VALUES
    ('00000000-0000-4000-8000-000000000021', 10, true, 2, 1, 30, 30, 0),
    ('00000000-0000-4000-8000-000000000022', 10, true, 2, 1, 30, 30, 0);

INSERT INTO cobranca_programada (id, pessoa_id, plano_id, patrocinador_id, contribuicao_participante,
                                 contribuicao_patronal, contribuicao_extraordinaria, custeio_administrativo, inicio,
                                 versao) VALUES
    ('00000000-0000-4000-8000-0000000000d1', '00000000-0000-4000-8000-000000000053',
     '00000000-0000-4000-8000-000000000022', '00000000-0000-4000-8000-000000000012', 450, 450, 0, 36,
     date_trunc('month', current_date), 0);

-- Duas vencidas, uma delas com o prazo da notificação encerrado, uma a vencer e uma paga.
INSERT INTO cobranca (id, numero, pessoa_id, nome, plano_id, patrocinador_id, competencia, contribuicao_participante,
                      contribuicao_patronal, contribuicao_extraordinaria, custeio_administrativo, atualizacao, vencimento,
                      limite_pagamento, multa_percentual, juros_mensal, notificar_em, dias_regularizacao, notificada_em,
                      regularizar_ate, situacao, saldo, data_quitacao, criada_por, criada_em, atualizada_em, versao)
SELECT ('00000000-0000-4000-8000-0000000000e' || exemplo.numero)::uuid, nextval('cobranca_numero'), pessoa::uuid, nome,
       '00000000-0000-4000-8000-000000000022', patrocinador::uuid,
       date_trunc('month', vencimento) - interval '1 month', participante, patronal, 0, custeio, 0, vencimento, limite,
       2, 1, limite + 30, 30, notificada, notificada + 30, situacao,
       CASE WHEN situacao = 'ABERTA' THEN participante + patronal + custeio ELSE 0 END,
       CASE WHEN situacao = 'PAGA' THEN vencimento END, 'gestora.teste', vencimento - interval '20 days', now(), 0
FROM (VALUES
    (1, '00000000-0000-4000-8000-000000000053', 'Participante Fictícia Três', '00000000-0000-4000-8000-000000000012',
     450, 450, 36, current_date - 75, current_date - 40, 'ABERTA'),
    (2, '00000000-0000-4000-8000-000000000053', 'Participante Fictícia Três', '00000000-0000-4000-8000-000000000012',
     450, 450, 36, current_date - 45, NULL, 'ABERTA'),
    (3, NULL, 'Empresa Patrocinadora Exemplo', '00000000-0000-4000-8000-000000000011',
     24000, 24000, 1920, current_date + 10, NULL, 'ABERTA'),
    (4, NULL, 'Empresa Patrocinadora Exemplo', '00000000-0000-4000-8000-000000000011',
     23500, 23500, 1880, current_date - 20, NULL, 'PAGA')
) AS exemplo (numero, pessoa, nome, patrocinador, participante, patronal, custeio, vencimento, notificada, situacao)
-- O sábado e o domingo passam para a segunda-feira; os feriados são ignorados nestes exemplos.
CROSS JOIN LATERAL (SELECT vencimento + CASE extract(isodow FROM vencimento) WHEN 6 THEN 2 WHEN 7 THEN 1 ELSE 0 END)
    AS prazo (limite)
ORDER BY exemplo.numero;

INSERT INTO recebimento (id, cobranca_id, data, valor, meio, identificacao, registrado_por, registrado_em) VALUES
    ('00000000-0000-4000-8000-0000000000f1', '00000000-0000-4000-8000-0000000000e4', current_date - 20, 48880,
     'TRANSFERENCIA', 'TED 000123', 'gestora.teste', now() - interval '19 days');

INSERT INTO andamento_cobranca (id, cobranca_id, ordem, tipo, descricao, autor, momento) VALUES
    ('00000000-0000-4000-8000-0000000000f2', '00000000-0000-4000-8000-0000000000e1', 1, 'NOTIFICACAO',
     'Carta com aviso de recebimento.', 'gestora.teste', now() - interval '40 days'),
    ('00000000-0000-4000-8000-0000000000f3', '00000000-0000-4000-8000-0000000000e4', 1, 'RECEBIMENTO',
     'R$ 48.880,00.', 'gestora.teste', now() - interval '19 days');

INSERT INTO tratamento_dados (id, finalidade, dados, origem, base_legal, compartilhamento, prazo_guarda, versao) VALUES
    ('00000000-0000-4000-8000-000000000085', 'Cobrança de contribuições (exemplo)',
     'Nome, valores devidos, pagamentos, notificações e contatos', 'O próprio titular, o patrocinador e o banco',
     'EXECUCAO_DE_CONTRATO', NULL, 'A definir pelo fundo', 0);

COMMIT;
