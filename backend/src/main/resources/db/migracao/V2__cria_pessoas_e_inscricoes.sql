-- Cadastro básico de participantes e assistidos.

CREATE TABLE pessoa (
    id              uuid         PRIMARY KEY,
    cpf             varchar(11)  NOT NULL UNIQUE CHECK (cpf ~ '^[0-9]{11}$'),
    nome            varchar(200) NOT NULL,
    data_nascimento date         NOT NULL,
    email           varchar(254),
    telefone        varchar(20),
    versao          bigint       NOT NULL
);

CREATE INDEX pessoa_nome ON pessoa (lower(nome));

-- Inscrição de uma pessoa em um plano por um patrocinador. A mesma pessoa pode ter várias
-- inscrições, cada uma com situação própria. A chave composta exige o convênio de adesão.
CREATE TABLE inscricao (
    id              uuid        PRIMARY KEY,
    pessoa_id       uuid        NOT NULL REFERENCES pessoa,
    plano_id        uuid        NOT NULL,
    patrocinador_id uuid        NOT NULL,
    matricula       varchar(30) NOT NULL,
    situacao        varchar(20) NOT NULL
        CHECK (situacao IN ('ATIVO', 'AUTOPATROCINADO', 'BPD', 'ASSISTIDO', 'DESLIGADO')),
    data_inscricao  date        NOT NULL,
    UNIQUE (pessoa_id, plano_id, patrocinador_id),
    UNIQUE (plano_id, patrocinador_id, matricula),
    FOREIGN KEY (plano_id, patrocinador_id) REFERENCES convenio_adesao (plano_id, patrocinador_id)
);
