-- Importação de participantes por arquivo. O conteúdo de cada linha é cifrado pela aplicação e
-- apagado quando a linha é aceita; só as pendentes e as rejeitadas o mantêm, para reprocessamento.
CREATE TABLE carga (
    id            uuid         PRIMARY KEY,
    arquivo       varchar(200) NOT NULL,
    usuario       varchar(255) NOT NULL,
    situacao      varchar(20)  NOT NULL CHECK (situacao IN ('PROCESSANDO', 'CONCLUIDA', 'INTERROMPIDA')),
    recebida_em   timestamptz  NOT NULL DEFAULT now(),
    -- Avança durante o processamento; se parar por muito tempo, a carga pode ser retomada.
    atualizada_em timestamptz  NOT NULL DEFAULT now()
);

CREATE INDEX carga_recebida_em ON carga (recebida_em);

CREATE TABLE carga_linha (
    carga_id uuid         NOT NULL REFERENCES carga,
    numero   integer      NOT NULL,
    situacao varchar(20)  NOT NULL
        CHECK (situacao IN ('PENDENTE', 'INCLUIDA', 'ATUALIZADA', 'SEM_ALTERACAO', 'REJEITADA')),
    conteudo text,
    motivo   varchar(500),
    PRIMARY KEY (carga_id, numero),
    CHECK (situacao NOT IN ('PENDENTE', 'REJEITADA') OR conteudo IS NOT NULL)
);

GRANT SELECT, INSERT, UPDATE, DELETE ON carga, carga_linha TO "${usuarioAplicacao}";
