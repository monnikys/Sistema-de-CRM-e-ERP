-- Restrição de acesso por plano e por patrocinador. Um campo nulo significa "todos".
CREATE TABLE autorizacao_acesso (
    id              uuid         PRIMARY KEY,
    login           varchar(255) NOT NULL CHECK (login = lower(login)),
    plano_id        uuid REFERENCES plano,
    patrocinador_id uuid REFERENCES patrocinador,
    CHECK (plano_id IS NOT NULL OR patrocinador_id IS NOT NULL),
    UNIQUE NULLS NOT DISTINCT (login, plano_id, patrocinador_id)
);

GRANT SELECT, INSERT, UPDATE, DELETE ON autorizacao_acesso TO "${usuarioAplicacao}";
