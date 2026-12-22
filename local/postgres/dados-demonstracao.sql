-- Fundo fictício para desenvolvimento: um plano BD fechado, um plano CD ativo, dois
-- patrocinadores, três participantes e o inventário de tratamentos.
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
    ('00000000-0000-4000-8000-000000000064', '00000000-0000-4000-8000-000000000053', '00000000-0000-4000-8000-000000000022', '00000000-0000-4000-8000-000000000012', '3003', 'ATIVO', '2015-04-01');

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

COMMIT;
