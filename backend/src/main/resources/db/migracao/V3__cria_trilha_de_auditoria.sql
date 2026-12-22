-- Trilha de auditoria: somente inserção. Nunca grava valores de dados pessoais, apenas quem fez
-- o quê, quando, de onde e sobre quais pessoas.
CREATE TABLE registro_auditoria (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    momento    timestamptz  NOT NULL DEFAULT clock_timestamp(),
    usuario    varchar(255) NOT NULL,
    origem     varchar(45),
    acao       varchar(20)  NOT NULL,
    recurso    varchar(40)  NOT NULL,
    recurso_id uuid,
    -- Pessoas cujos dados foram consultados ou alterados.
    titulares  uuid[]       NOT NULL DEFAULT '{}',
    detalhes   jsonb        NOT NULL DEFAULT '{}'
);

CREATE INDEX registro_auditoria_momento ON registro_auditoria (momento);
CREATE INDEX registro_auditoria_usuario ON registro_auditoria (usuario, id);
CREATE INDEX registro_auditoria_titulares ON registro_auditoria USING gin (titulares);

CREATE FUNCTION impedir_alteracao_da_auditoria() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'A trilha de auditoria não pode ser alterada nem apagada.';
END
$$;

CREATE TRIGGER auditoria_somente_insercao
    BEFORE UPDATE OR DELETE OR TRUNCATE ON registro_auditoria
    FOR EACH STATEMENT EXECUTE FUNCTION impedir_alteracao_da_auditoria();

-- Quando as migrações usam um usuário próprio (recomendado), a aplicação não é dona das tabelas:
-- ela lê e grava os cadastros, mas na auditoria só consulta e insere, e não consegue remover o gatilho.
GRANT USAGE ON SCHEMA public TO "${usuarioAplicacao}";
GRANT SELECT, INSERT, UPDATE, DELETE ON
    entidade, plano, regulamento, patrocinador, convenio_adesao, pessoa, inscricao TO "${usuarioAplicacao}";
GRANT SELECT, INSERT ON registro_auditoria TO "${usuarioAplicacao}";
