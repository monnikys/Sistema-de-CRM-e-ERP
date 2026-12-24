-- Cobrança de contribuições pagas diretamente ao fundo, por participantes e por patrocinadores.

-- Condições de cada plano, definidas pelo regulamento e pelo plano de custeio. Sem regra, não há cobrança.
CREATE TABLE regra_cobranca (
    plano_id          uuid          PRIMARY KEY REFERENCES plano,
    dia_vencimento    integer       NOT NULL CHECK (dia_vencimento BETWEEN 1 AND 28),
    -- Vencimento no mês seguinte ao da competência ou no próprio mês.
    mes_seguinte      boolean       NOT NULL,
    multa_percentual  numeric(5, 2) NOT NULL CHECK (multa_percentual BETWEEN 0 AND 20),
    juros_mensal      numeric(5, 2) NOT NULL CHECK (juros_mensal BETWEEN 0 AND 10),
    -- Dias de atraso até a notificação e dias dados na notificação para regularizar.
    dias_notificacao  integer       NOT NULL CHECK (dias_notificacao BETWEEN 1 AND 180),
    dias_regularizacao integer      NOT NULL CHECK (dias_regularizacao BETWEEN 1 AND 180),
    versao            bigint        NOT NULL
);

-- Valores cobrados todo mês de um participante, como o autopatrocinado e o que está em BPD.
CREATE TABLE cobranca_programada (
    id                          uuid           PRIMARY KEY,
    pessoa_id                   uuid           NOT NULL REFERENCES pessoa,
    plano_id                    uuid           NOT NULL,
    patrocinador_id             uuid           NOT NULL,
    contribuicao_participante   numeric(15, 2) NOT NULL CHECK (contribuicao_participante >= 0),
    contribuicao_patronal       numeric(15, 2) NOT NULL CHECK (contribuicao_patronal >= 0),
    contribuicao_extraordinaria numeric(15, 2) NOT NULL CHECK (contribuicao_extraordinaria >= 0),
    custeio_administrativo      numeric(15, 2) NOT NULL CHECK (custeio_administrativo >= 0),
    -- Primeira e última competências, sempre no dia 1º; sem fim, vale até ser encerrada.
    inicio                      date           NOT NULL CHECK (extract(day FROM inicio) = 1),
    fim                         date           CHECK (extract(day FROM fim) = 1),
    versao                      bigint         NOT NULL,
    UNIQUE (pessoa_id, plano_id, patrocinador_id),
    FOREIGN KEY (pessoa_id, plano_id, patrocinador_id) REFERENCES inscricao (pessoa_id, plano_id, patrocinador_id),
    CHECK (fim >= inicio),
    CHECK (contribuicao_participante + contribuicao_patronal + contribuicao_extraordinaria
        + custeio_administrativo > 0)
);

CREATE INDEX cobranca_programada_plano ON cobranca_programada (plano_id);

CREATE SEQUENCE cobranca_numero;

CREATE TABLE cobranca (
    id                          uuid           PRIMARY KEY,
    numero                      bigint         NOT NULL UNIQUE,
    -- Nula nas cobranças feitas à mão.
    programada_id               uuid           REFERENCES cobranca_programada,
    -- Nula quando quem deve é o patrocinador.
    pessoa_id                   uuid           REFERENCES pessoa,
    -- Nome de quem deve, na data da emissão.
    nome                        varchar(200)   NOT NULL,
    plano_id                    uuid           NOT NULL,
    patrocinador_id             uuid           NOT NULL,
    competencia                 date           NOT NULL CHECK (extract(day FROM competencia) = 1),
    contribuicao_participante   numeric(15, 2) NOT NULL CHECK (contribuicao_participante >= 0),
    contribuicao_patronal       numeric(15, 2) NOT NULL CHECK (contribuicao_patronal >= 0),
    contribuicao_extraordinaria numeric(15, 2) NOT NULL CHECK (contribuicao_extraordinaria >= 0),
    custeio_administrativo      numeric(15, 2) NOT NULL CHECK (custeio_administrativo >= 0),
    -- Correção pelo índice ou pela cota do plano, calculada pelo fundo e informada em caso de atraso.
    atualizacao                 numeric(15, 2) NOT NULL CHECK (atualizacao >= 0),
    descricao                   varchar(500),
    vencimento                  date           NOT NULL,
    -- Último dia para pagar sem encargos: o vencimento ou o dia útil seguinte.
    limite_pagamento            date           NOT NULL,
    -- Condições copiadas da regra: uma mudança na regra não altera o que já foi cobrado.
    multa_percentual            numeric(5, 2)  NOT NULL,
    juros_mensal                numeric(5, 2)  NOT NULL,
    notificar_em                date           NOT NULL,
    dias_regularizacao          integer        NOT NULL,
    notificada_em               date,
    regularizar_ate             date,
    situacao                    varchar(20)    NOT NULL CHECK (situacao IN ('ABERTA', 'PAGA', 'CANCELADA')),
    -- Valor ainda não pago, sem multa nem juros, que são calculados na consulta.
    saldo                       numeric(15, 2) NOT NULL CHECK (saldo >= 0),
    data_quitacao               date,
    criada_por                  varchar(255)   NOT NULL,
    criada_em                   timestamptz    NOT NULL,
    atualizada_em               timestamptz    NOT NULL,
    versao                      bigint         NOT NULL,
    -- Vale também para as canceladas: a geração mensal nunca repete uma cobrança.
    UNIQUE (programada_id, competencia),
    FOREIGN KEY (plano_id, patrocinador_id) REFERENCES convenio_adesao (plano_id, patrocinador_id),
    CHECK (contribuicao_participante + contribuicao_patronal + contribuicao_extraordinaria
        + custeio_administrativo > 0),
    CHECK (limite_pagamento >= vencimento),
    CHECK ((notificada_em IS NULL) = (regularizar_ate IS NULL)),
    CHECK ((situacao = 'PAGA') = (data_quitacao IS NOT NULL)),
    CHECK ((situacao = 'ABERTA') = (saldo > 0))
);

CREATE INDEX cobranca_pessoa ON cobranca (pessoa_id);
CREATE INDEX cobranca_plano ON cobranca (plano_id, competencia);
CREATE INDEX cobranca_aberta ON cobranca (limite_pagamento) WHERE situacao = 'ABERTA';

-- Valores recebidos. Um engano é estornado, nunca apagado nem alterado.
CREATE TABLE recebimento (
    id              uuid           PRIMARY KEY,
    cobranca_id     uuid           NOT NULL REFERENCES cobranca,
    data            date           NOT NULL,
    valor           numeric(15, 2) NOT NULL CHECK (valor > 0),
    meio            varchar(20)    NOT NULL
        CHECK (meio IN ('BOLETO', 'PIX', 'DEBITO_EM_CONTA', 'TRANSFERENCIA')),
    -- Número do documento no extrato do banco.
    identificacao   varchar(100),
    registrado_por  varchar(255)   NOT NULL,
    registrado_em   timestamptz    NOT NULL,
    estornado_por   varchar(255),
    estornado_em    timestamptz,
    CHECK ((estornado_em IS NULL) = (estornado_por IS NULL))
);

CREATE INDEX recebimento_cobranca ON recebimento (cobranca_id);
CREATE INDEX recebimento_data ON recebimento (data) WHERE estornado_em IS NULL;
-- Impede lançar duas vezes o mesmo documento na mesma cobrança.
CREATE UNIQUE INDEX recebimento_documento ON recebimento (cobranca_id, identificacao) WHERE estornado_em IS NULL;

-- Histórico da cobrança, somente de inclusão.
CREATE TABLE andamento_cobranca (
    id          uuid          PRIMARY KEY,
    cobranca_id uuid          NOT NULL REFERENCES cobranca,
    ordem       integer       NOT NULL,
    tipo        varchar(20)   NOT NULL
        CHECK (tipo IN ('CONTATO', 'NOTIFICACAO', 'ATUALIZACAO', 'RECEBIMENTO', 'ESTORNO', 'CANCELAMENTO')),
    descricao   varchar(2000) NOT NULL,
    autor       varchar(255)  NOT NULL,
    momento     timestamptz   NOT NULL,
    UNIQUE (cobranca_id, ordem)
);

GRANT SELECT, INSERT, UPDATE ON regra_cobranca, cobranca_programada, cobranca TO "${usuarioAplicacao}";
GRANT SELECT, INSERT, UPDATE (estornado_por, estornado_em) ON recebimento TO "${usuarioAplicacao}";
GRANT SELECT, INSERT ON andamento_cobranca TO "${usuarioAplicacao}";
GRANT USAGE ON SEQUENCE cobranca_numero TO "${usuarioAplicacao}";
