-- LGPD: inventário dos tratamentos de dados e pedidos dos titulares.

CREATE TABLE tratamento_dados (
    id               uuid          PRIMARY KEY,
    finalidade       varchar(200)  NOT NULL,
    dados            varchar(1000) NOT NULL,
    origem           varchar(500)  NOT NULL,
    base_legal       varchar(40)   NOT NULL CHECK (base_legal IN (
        'CONSENTIMENTO', 'OBRIGACAO_LEGAL', 'POLITICA_PUBLICA', 'ESTUDO_POR_ORGAO_DE_PESQUISA',
        'EXECUCAO_DE_CONTRATO', 'EXERCICIO_DE_DIREITOS', 'PROTECAO_DA_VIDA', 'TUTELA_DA_SAUDE',
        'LEGITIMO_INTERESSE', 'PROTECAO_DO_CREDITO')),
    compartilhamento varchar(1000),
    prazo_guarda     varchar(500)  NOT NULL,
    versao           bigint        NOT NULL
);

CREATE SEQUENCE pedido_titular_numero;

CREATE TABLE pedido_titular (
    id             uuid          PRIMARY KEY,
    numero         bigint        NOT NULL UNIQUE,
    pessoa_id      uuid          NOT NULL REFERENCES pessoa,
    tipo           varchar(40)   NOT NULL CHECK (tipo IN (
        'CONFIRMACAO_OU_ACESSO', 'CORRECAO', 'ANONIMIZACAO_BLOQUEIO_OU_ELIMINACAO', 'PORTABILIDADE',
        'INFORMACAO_DE_COMPARTILHAMENTO', 'INFORMACAO_SOBRE_CONSENTIMENTO', 'REVOGACAO_DO_CONSENTIMENTO')),
    situacao       varchar(20)   NOT NULL CHECK (situacao IN ('ABERTO', 'EM_ANALISE', 'ATENDIDO', 'RECUSADO')),
    descricao      varchar(2000) NOT NULL,
    data_pedido    date          NOT NULL,
    prazo          date          NOT NULL,
    data_conclusao date,
    resposta       varchar(4000),
    versao         bigint        NOT NULL,
    CHECK ((situacao IN ('ATENDIDO', 'RECUSADO')) = (data_conclusao IS NOT NULL)),
    CHECK (data_conclusao IS NULL OR resposta IS NOT NULL)
);

CREATE INDEX pedido_titular_pessoa ON pedido_titular (pessoa_id);
CREATE INDEX pedido_titular_prazo ON pedido_titular (prazo) WHERE data_conclusao IS NULL;

GRANT SELECT, INSERT, UPDATE, DELETE ON tratamento_dados, pedido_titular TO "${usuarioAplicacao}";
GRANT USAGE ON SEQUENCE pedido_titular_numero TO "${usuarioAplicacao}";
