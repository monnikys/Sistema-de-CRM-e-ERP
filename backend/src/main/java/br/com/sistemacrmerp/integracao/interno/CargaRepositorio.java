package br.com.sistemacrmerp.integracao.interno;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Acesso às cargas por SQL direto, pois o volume de linhas não justifica o mapeamento em objetos.
 */
@Repository
class CargaRepositorio {

    private static final String RESUMO = """
            SELECT c.*, count(l.numero) AS total,
                   count(*) FILTER (WHERE l.situacao = 'PENDENTE') AS pendentes,
                   count(*) FILTER (WHERE l.situacao = 'INCLUIDA') AS incluidas,
                   count(*) FILTER (WHERE l.situacao = 'ATUALIZADA') AS atualizadas,
                   count(*) FILTER (WHERE l.situacao = 'SEM_ALTERACAO') AS sem_alteracao,
                   count(*) FILTER (WHERE l.situacao = 'REJEITADA') AS rejeitadas
            FROM %s c JOIN carga_linha l ON l.carga_id = c.id
            GROUP BY c.id, c.arquivo, c.usuario, c.situacao, c.recebida_em, c.atualizada_em
            ORDER BY c.recebida_em DESC
            """;

    private final JdbcTemplate jdbc;

    CargaRepositorio(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    void incluir(UUID id, String arquivo, String usuario) {
        jdbc.update("INSERT INTO carga (id, arquivo, usuario, situacao) VALUES (?, ?, ?, 'PROCESSANDO')",
                id, arquivo, usuario);
    }

    void incluirLinhas(UUID carga, List<LinhaCifrada> linhas) {
        jdbc.batchUpdate("INSERT INTO carga_linha (carga_id, numero, situacao, conteudo) VALUES (?, ?, 'PENDENTE', ?)",
                linhas, 1000, (comando, linha) -> {
                    comando.setObject(1, carga);
                    comando.setInt(2, linha.numero());
                    comando.setString(3, linha.conteudo());
                });
    }

    List<Integer> pendentes(UUID carga) {
        return jdbc.queryForList(
                "SELECT numero FROM carga_linha WHERE carga_id = ? AND situacao = 'PENDENTE' ORDER BY numero",
                Integer.class, carga);
    }

    /** Reserva a linha até o fim da transação; vazio se ela já foi ou está sendo processada. */
    Optional<String> reservar(UUID carga, int numero) {
        return jdbc.queryForList("""
                SELECT conteudo FROM carga_linha
                WHERE carga_id = ? AND numero = ? AND situacao = 'PENDENTE' FOR UPDATE SKIP LOCKED
                """, String.class, carga, numero).stream().findFirst();
    }

    void aceitar(UUID carga, int numero, String situacao) {
        jdbc.update("""
                UPDATE carga_linha SET situacao = ?, conteudo = NULL, motivo = NULL
                WHERE carga_id = ? AND numero = ?
                """, situacao, carga, numero);
    }

    void rejeitar(UUID carga, int numero, String motivo) {
        jdbc.update("""
                UPDATE carga_linha SET situacao = 'REJEITADA', motivo = ?
                WHERE carga_id = ? AND numero = ? AND situacao = 'PENDENTE'
                """, motivo, carga, numero);
    }

    void atualizar(UUID carga, String situacao) {
        jdbc.update("UPDATE carga SET situacao = ?, atualizada_em = now() WHERE id = ?", situacao, carga);
    }

    /** Retoma uma carga que não esteja em processamento, ou cujo processamento tenha parado. */
    boolean retomar(UUID carga, Duration semAvanco) {
        return jdbc.update("""
                UPDATE carga SET situacao = 'PROCESSANDO', atualizada_em = now()
                WHERE id = ? AND (situacao <> 'PROCESSANDO' OR atualizada_em < now() - make_interval(secs => ?))
                """, carga, (double) semAvanco.toSeconds()) == 1;
    }

    void devolverRejeitadas(UUID carga) {
        jdbc.update("""
                UPDATE carga_linha SET situacao = 'PENDENTE', motivo = NULL
                WHERE carga_id = ? AND situacao = 'REJEITADA'
                """, carga);
    }

    long quantidade() {
        return jdbc.queryForObject("SELECT count(*) FROM carga", Long.class);
    }

    List<Carga> listar(int limite, long salto) {
        return jdbc.query(RESUMO.formatted(
                "(SELECT * FROM carga ORDER BY recebida_em DESC LIMIT ? OFFSET ?)"), CargaRepositorio::ler,
                limite, salto);
    }

    Optional<Carga> buscar(UUID id) {
        return jdbc.query(RESUMO.formatted("(SELECT * FROM carga WHERE id = ?)"), CargaRepositorio::ler, id)
                .stream().findFirst();
    }

    List<Rejeicao> rejeicoes(UUID carga, int limite) {
        return jdbc.query("""
                SELECT numero, motivo FROM carga_linha
                WHERE carga_id = ? AND situacao = 'REJEITADA' ORDER BY numero LIMIT ?
                """, (linha, numero) -> new Rejeicao(linha.getInt("numero"), linha.getString("motivo")),
                carga, limite);
    }

    private static Carga ler(ResultSet linha, int numero) throws SQLException {
        return new Carga(linha.getObject("id", UUID.class), linha.getString("arquivo"), linha.getString("usuario"),
                linha.getString("situacao"), linha.getObject("recebida_em", OffsetDateTime.class).toInstant(),
                linha.getObject("atualizada_em", OffsetDateTime.class).toInstant(), linha.getInt("total"),
                linha.getInt("pendentes"), linha.getInt("incluidas"), linha.getInt("atualizadas"),
                linha.getInt("sem_alteracao"), linha.getInt("rejeitadas"));
    }

    record LinhaCifrada(int numero, String conteudo) {
    }

    record Carga(UUID id, String arquivo, String usuario, String situacao, Instant recebidaEm, Instant atualizadaEm,
            int total, int pendentes, int incluidas, int atualizadas, int semAlteracao, int rejeitadas) {
    }

    record Rejeicao(int linha, String motivo) {
    }
}
