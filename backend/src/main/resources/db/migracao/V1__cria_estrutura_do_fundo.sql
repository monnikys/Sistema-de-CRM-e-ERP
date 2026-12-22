-- Estrutura do fundo: entidade, planos, regulamentos, patrocinadores e convênios de adesão.

-- Cada fundo tem um ambiente dedicado; por isso, a tabela aceita uma única entidade.
CREATE TABLE entidade (
    id            uuid         PRIMARY KEY,
    unica         boolean      NOT NULL DEFAULT true UNIQUE CHECK (unica),
    cnpj          varchar(14)  NOT NULL,
    razao_social  varchar(200) NOT NULL,
    sigla         varchar(30)  NOT NULL,
    codigo_previc varchar(20),
    versao        bigint       NOT NULL
);

CREATE TABLE plano (
    id              uuid         PRIMARY KEY,
    cnpb            varchar(10)  NOT NULL UNIQUE CHECK (cnpb ~ '^[0-9]{10}$'),
    nome            varchar(200) NOT NULL,
    modalidade      varchar(2)   NOT NULL CHECK (modalidade IN ('BD', 'CD', 'CV')),
    situacao        varchar(30)  NOT NULL
        CHECK (situacao IN ('ATIVO', 'FECHADO_A_NOVAS_ADESOES', 'EM_EXTINCAO')),
    data_inicio     date         NOT NULL,
    data_fechamento date,
    versao          bigint       NOT NULL,
    CHECK ((situacao = 'ATIVO') = (data_fechamento IS NULL)),
    CHECK (data_fechamento >= data_inicio)
);

-- O fim da vigência não é gravado: cada regulamento vale até a véspera do início do seguinte.
-- Assim, não há como existir sobreposição nem intervalo sem regulamento.
CREATE TABLE regulamento (
    id              uuid         PRIMARY KEY,
    plano_id        uuid         NOT NULL REFERENCES plano,
    identificacao   varchar(200) NOT NULL,
    inicio_vigencia date         NOT NULL,
    UNIQUE (plano_id, inicio_vigencia)
);

CREATE TABLE patrocinador (
    id           uuid         PRIMARY KEY,
    cnpj         varchar(14)  NOT NULL UNIQUE,
    razao_social varchar(200) NOT NULL,
    tipo         varchar(12)  NOT NULL CHECK (tipo IN ('PATROCINADOR', 'INSTITUIDOR')),
    versao       bigint       NOT NULL
);

-- Vínculo entre um plano e um patrocinador ou instituidor.
CREATE TABLE convenio_adesao (
    id              uuid PRIMARY KEY,
    plano_id        uuid NOT NULL REFERENCES plano,
    patrocinador_id uuid NOT NULL REFERENCES patrocinador,
    data_inicio     date NOT NULL,
    data_fim        date,
    UNIQUE (plano_id, patrocinador_id),
    CHECK (data_fim >= data_inicio)
);

CREATE INDEX convenio_adesao_patrocinador ON convenio_adesao (patrocinador_id);
