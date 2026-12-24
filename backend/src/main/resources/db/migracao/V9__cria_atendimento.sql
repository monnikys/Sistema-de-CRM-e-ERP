-- Atendimento com protocolo: pedidos e manifestações de participantes e de outras pessoas.

CREATE TABLE assunto_atendimento (
    id         uuid         PRIMARY KEY,
    nome       varchar(100) NOT NULL,
    -- Prazo de resposta em dias corridos.
    prazo_dias integer      NOT NULL CHECK (prazo_dias BETWEEN 1 AND 180),
    -- Um assunto inativo não aparece em novos registros, mas continua nos antigos.
    ativo      boolean      NOT NULL,
    versao     bigint       NOT NULL
);

CREATE UNIQUE INDEX assunto_atendimento_nome ON assunto_atendimento (lower(nome));

-- Lista inicial, com prazos sugeridos; cada fundo ajusta a sua na tela de assuntos.
INSERT INTO assunto_atendimento (id, nome, prazo_dias, ativo, versao) VALUES
    (gen_random_uuid(), 'Adesão ao plano', 5, true, 0),
    (gen_random_uuid(), 'Aposentadoria e benefícios', 10, true, 0),
    (gen_random_uuid(), 'Atualização de cadastro', 5, true, 0),
    (gen_random_uuid(), 'Contribuições', 10, true, 0),
    (gen_random_uuid(), 'Extrato e saldo', 5, true, 0),
    (gen_random_uuid(), 'Resgate, portabilidade, BPD e autopatrocínio', 10, true, 0),
    (gen_random_uuid(), 'Outros assuntos', 10, true, 0);

CREATE SEQUENCE atendimento_numero;

CREATE TABLE atendimento (
    id              uuid          PRIMARY KEY,
    protocolo       varchar(30)   NOT NULL UNIQUE,
    -- Nulo quando a pessoa atendida não tem cadastro, como um familiar.
    pessoa_id       uuid          REFERENCES pessoa,
    nome            varchar(200)  NOT NULL,
    -- Quem fala em nome da pessoa atendida, quando não é ela mesma.
    representante   varchar(200),
    email           varchar(254),
    telefone        varchar(20),
    -- Nulos quando o assunto não é de um plano específico.
    plano_id        uuid,
    patrocinador_id uuid,
    tipo            varchar(20)   NOT NULL
        CHECK (tipo IN ('SOLICITACAO', 'INFORMACAO', 'RECLAMACAO', 'SUGESTAO', 'ELOGIO')),
    canal           varchar(20)   NOT NULL
        CHECK (canal IN ('TELEFONE', 'EMAIL', 'MENSAGEM', 'PRESENCIAL', 'SITE', 'CARTA')),
    assunto_id      uuid          NOT NULL REFERENCES assunto_atendimento,
    descricao       varchar(4000) NOT NULL,
    situacao        varchar(20)   NOT NULL CHECK (situacao IN ('ABERTO', 'AGUARDANDO', 'CONCLUIDO')),
    -- Login de quem cuida do atendimento.
    responsavel     varchar(255)  NOT NULL CHECK (responsavel = lower(responsavel)),
    recebido_em     date          NOT NULL,
    -- Início da contagem: o recebimento ou, depois de uma reabertura, a data dela.
    prazo_desde     date          NOT NULL,
    prazo           date          NOT NULL,
    resultado       varchar(20)   CHECK (resultado IN ('ATENDIDO', 'NEGADO', 'CANCELADO')),
    resposta        varchar(4000),
    data_conclusao  date,
    criado_por      varchar(255)  NOT NULL,
    criado_em       timestamptz   NOT NULL,
    atualizado_em   timestamptz   NOT NULL,
    versao          bigint        NOT NULL,
    FOREIGN KEY (plano_id, patrocinador_id) REFERENCES convenio_adesao (plano_id, patrocinador_id),
    CHECK ((plano_id IS NULL) = (patrocinador_id IS NULL)),
    CHECK (prazo >= prazo_desde),
    -- Pedido de informação: até 30 dias (Resolução CNPC 32/2019, art. 10).
    CHECK (tipo <> 'INFORMACAO' OR prazo <= prazo_desde + 30),
    CHECK (CASE WHEN situacao = 'CONCLUIDO'
        THEN resultado IS NOT NULL AND resposta IS NOT NULL AND data_conclusao IS NOT NULL
        ELSE resultado IS NULL AND resposta IS NULL AND data_conclusao IS NULL END)
);

CREATE INDEX atendimento_pessoa ON atendimento (pessoa_id);
CREATE INDEX atendimento_assunto ON atendimento (assunto_id);
CREATE INDEX atendimento_pendente ON atendimento (prazo) WHERE situacao <> 'CONCLUIDO';
CREATE INDEX atendimento_conclusao ON atendimento (data_conclusao) WHERE situacao = 'CONCLUIDO';

-- Histórico do atendimento, somente de inclusão.
CREATE TABLE andamento_atendimento (
    id             uuid          PRIMARY KEY,
    atendimento_id uuid          NOT NULL REFERENCES atendimento,
    ordem          integer       NOT NULL,
    tipo           varchar(20)   NOT NULL
        CHECK (tipo IN ('ANOTACAO', 'CONTATO', 'ENCAMINHAMENTO', 'ESPERA', 'RETOMADA', 'CLASSIFICACAO',
                        'PRAZO', 'CONCLUSAO', 'REABERTURA')),
    descricao      varchar(5000) NOT NULL,
    autor          varchar(255)  NOT NULL,
    momento        timestamptz   NOT NULL,
    UNIQUE (atendimento_id, ordem)
);

GRANT SELECT, INSERT, UPDATE ON assunto_atendimento, atendimento TO "${usuarioAplicacao}";
GRANT SELECT, INSERT ON andamento_atendimento TO "${usuarioAplicacao}";
GRANT USAGE ON SEQUENCE atendimento_numero TO "${usuarioAplicacao}";
