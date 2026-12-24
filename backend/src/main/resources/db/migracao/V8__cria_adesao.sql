-- CRM de adesão: pessoas elegíveis a um plano, contatos feitos com elas e propostas de adesão.

-- O CPF não é pedido no primeiro contato; ele só entra na proposta.
CREATE TABLE oportunidade (
    id              uuid         PRIMARY KEY,
    nome            varchar(200) NOT NULL,
    email           varchar(254),
    telefone        varchar(20),
    plano_id        uuid         NOT NULL,
    patrocinador_id uuid         NOT NULL,
    origem          varchar(30)  NOT NULL
        CHECK (origem IN ('INDICACAO_DO_PATROCINADOR', 'INICIATIVA_PROPRIA', 'EVENTO', 'CAMPANHA',
                          'INDICACAO_DE_PARTICIPANTE', 'OUTRA')),
    etapa           varchar(20)  NOT NULL
        CHECK (etapa IN ('NOVA', 'CONTATADA', 'INTERESSADA', 'EM_PROPOSTA', 'ADERIU', 'PERDIDA')),
    motivo_perda    varchar(30)
        CHECK (motivo_perda IN ('SEM_INTERESSE', 'SEM_ORCAMENTO', 'POSSUI_OUTRO_PLANO', 'NAO_ELEGIVEL',
                                'SEM_RETORNO', 'NAO_QUER_CONTATO', 'OUTRO')),
    -- Login de quem acompanha a pessoa.
    responsavel     varchar(255) NOT NULL CHECK (responsavel = lower(responsavel)),
    -- Preenchido na aprovação da proposta.
    pessoa_id       uuid REFERENCES pessoa,
    criada_em       timestamptz  NOT NULL,
    atualizada_em   timestamptz  NOT NULL,
    versao          bigint       NOT NULL,
    FOREIGN KEY (plano_id, patrocinador_id) REFERENCES convenio_adesao (plano_id, patrocinador_id),
    CHECK ((etapa = 'PERDIDA') = (motivo_perda IS NOT NULL)),
    CHECK ((etapa = 'ADERIU') = (pessoa_id IS NOT NULL))
);

CREATE INDEX oportunidade_etapa ON oportunidade (etapa, atualizada_em);
CREATE INDEX oportunidade_responsavel ON oportunidade (responsavel);
CREATE INDEX oportunidade_pessoa ON oportunidade (pessoa_id);

CREATE TABLE atividade (
    id              uuid          PRIMARY KEY,
    oportunidade_id uuid          NOT NULL REFERENCES oportunidade,
    tipo            varchar(20)   NOT NULL
        CHECK (tipo IN ('LIGACAO', 'EMAIL', 'MENSAGEM', 'REUNIAO', 'TAREFA')),
    descricao       varchar(1000) NOT NULL,
    data            date          NOT NULL,
    criada_por      varchar(255)  NOT NULL,
    concluida_em    timestamptz,
    concluida_por   varchar(255),
    resultado       varchar(1000),
    CHECK ((concluida_em IS NULL) = (concluida_por IS NULL)),
    CHECK (resultado IS NULL OR concluida_em IS NOT NULL)
);

CREATE INDEX atividade_oportunidade ON atividade (oportunidade_id);
CREATE INDEX atividade_pendente ON atividade (data) WHERE concluida_em IS NULL;

CREATE SEQUENCE proposta_adesao_numero;

CREATE TABLE proposta_adesao (
    id                      uuid         PRIMARY KEY,
    numero                  bigint       NOT NULL UNIQUE,
    oportunidade_id         uuid         NOT NULL REFERENCES oportunidade,
    -- Repetidos da oportunidade para impedir duas propostas em andamento para a mesma pessoa.
    plano_id                uuid         NOT NULL,
    patrocinador_id         uuid         NOT NULL,
    situacao                varchar(20)  NOT NULL
        CHECK (situacao IN ('EM_PREENCHIMENTO', 'EM_ANALISE', 'APROVADA', 'RECUSADA', 'CANCELADA')),
    cpf_cifrado             varchar(200) NOT NULL,
    cpf_indice              varchar(64)  NOT NULL,
    data_nascimento         date         NOT NULL,
    matricula               varchar(30)  NOT NULL,
    percentual_contribuicao numeric(5, 2) CHECK (percentual_contribuicao > 0 AND percentual_contribuicao <= 100),
    regime_tributario       varchar(20)  CHECK (regime_tributario IN ('PROGRESSIVO', 'REGRESSIVO')),
    -- Regulamento em vigor na assinatura, entregue à pessoa com o material explicativo.
    regulamento             varchar(200),
    data_assinatura         date,
    criada_em               timestamptz  NOT NULL,
    enviada_por             varchar(255),
    decidida_por            varchar(255),
    decidida_em             timestamptz,
    motivo                  varchar(1000),
    CHECK (situacao NOT IN ('EM_ANALISE', 'APROVADA', 'RECUSADA')
        OR (regulamento IS NOT NULL AND data_assinatura IS NOT NULL AND enviada_por IS NOT NULL)),
    -- Quem envia a proposta não pode decidi-la.
    CHECK (situacao NOT IN ('APROVADA', 'RECUSADA')
        OR (decidida_por IS NOT NULL AND decidida_em IS NOT NULL AND decidida_por <> enviada_por))
);

CREATE INDEX proposta_adesao_oportunidade ON proposta_adesao (oportunidade_id);
CREATE INDEX proposta_adesao_cpf ON proposta_adesao (cpf_indice);
CREATE UNIQUE INDEX proposta_adesao_em_andamento ON proposta_adesao (cpf_indice, plano_id, patrocinador_id)
    WHERE situacao IN ('EM_PREENCHIMENTO', 'EM_ANALISE');

GRANT SELECT, INSERT, UPDATE, DELETE ON oportunidade, atividade, proposta_adesao TO "${usuarioAplicacao}";
GRANT USAGE ON SEQUENCE proposta_adesao_numero TO "${usuarioAplicacao}";
