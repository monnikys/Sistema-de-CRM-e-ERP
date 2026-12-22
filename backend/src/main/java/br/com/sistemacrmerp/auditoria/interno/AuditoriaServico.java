package br.com.sistemacrmerp.auditoria.interno;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import br.com.sistemacrmerp.auditoria.Acao;
import br.com.sistemacrmerp.auditoria.TrilhaAuditoria;
import br.com.sistemacrmerp.comum.Pagina;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Grava e consulta a trilha de auditoria.
 *
 * <p>Depois de confirmado, cada registro também é escrito no log {@code auditoria}, que o ambiente
 * encaminha ao SIEM do fundo.
 */
@Service
class AuditoriaServico implements TrilhaAuditoria {

    static final int TAMANHO_PAGINA = 50;

    private static final Logger LOG_SIEM = LoggerFactory.getLogger("auditoria");
    private static final TypeReference<LinkedHashMap<String, Object>> MAPA = new TypeReference<>() {
    };

    private final JdbcClient jdbc;
    private final JsonMapper json;
    private final Clock relogio;

    AuditoriaServico(JdbcClient jdbc, JsonMapper json, Clock relogio) {
        this.jdbc = jdbc;
        this.json = json;
        this.relogio = relogio;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(Acao acao, String recurso, UUID recursoId, Collection<UUID> titulares,
            Map<String, ?> detalhes) {
        gravar(acao, recurso, recursoId, titulares, detalhes);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarNegativa(String recurso, UUID recursoId, Map<String, ?> detalhes) {
        gravar(Acao.ACESSO_NEGADO, recurso, recursoId, List.of(), detalhes);
    }

    private void gravar(Acao acao, String recurso, UUID recursoId, Collection<UUID> titulares,
            Map<String, ?> detalhes) {
        String usuario = usuarioAtual();
        String origem = origemAtual();
        String textoDetalhes = json.writeValueAsString(detalhes);
        long id = jdbc.sql("""
                INSERT INTO registro_auditoria (usuario, origem, acao, recurso, recurso_id, titulares, detalhes)
                VALUES (:usuario, :origem, :acao, :recurso, CAST(:recursoId AS uuid),
                        CAST(:titulares AS uuid[]), CAST(:detalhes AS jsonb))
                RETURNING id
                """)
                .param("usuario", usuario)
                .param("origem", origem)
                .param("acao", acao.name())
                .param("recurso", recurso)
                .param("recursoId", recursoId == null ? null : recursoId.toString())
                .param("titulares", vetor(titulares))
                .param("detalhes", textoDetalhes)
                .query(Long.class).single();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                LOG_SIEM.atInfo()
                        .addKeyValue("auditoria.id", id)
                        .addKeyValue("auditoria.usuario", usuario)
                        .addKeyValue("auditoria.origem", origem)
                        .addKeyValue("auditoria.acao", acao)
                        .addKeyValue("auditoria.recurso", recurso)
                        .addKeyValue("auditoria.recurso_id", recursoId)
                        .addKeyValue("auditoria.titulares", vetor(titulares))
                        .addKeyValue("auditoria.detalhes", textoDetalhes)
                        .log("Registro de auditoria");
            }
        });
    }

    @Transactional
    public Pagina<RegistroAuditoria> pesquisar(Filtro filtro) {
        StringBuilder condicoes = new StringBuilder(" WHERE true");
        Map<String, Object> parametros = new LinkedHashMap<>();
        if (filtro.usuario() != null && !filtro.usuario().isBlank()) {
            condicoes.append(" AND usuario = :usuario");
            parametros.put("usuario", filtro.usuario().strip().toLowerCase(Locale.ROOT));
        }
        if (filtro.acao() != null) {
            condicoes.append(" AND acao = :acao");
            parametros.put("acao", filtro.acao().name());
        }
        if (filtro.titularId() != null) {
            condicoes.append(" AND titulares @> CAST(:titular AS uuid[])");
            parametros.put("titular", vetor(List.of(filtro.titularId())));
        }
        if (filtro.inicio() != null) {
            condicoes.append(" AND momento >= :inicio");
            parametros.put("inicio", inicioDoDia(filtro.inicio()));
        }
        if (filtro.fim() != null) {
            condicoes.append(" AND momento < :fim");
            parametros.put("fim", inicioDoDia(filtro.fim().plusDays(1)));
        }
        int numero = filtro.pagina() == null ? 0 : filtro.pagina();
        long total = jdbc.sql("SELECT count(*) FROM registro_auditoria" + condicoes).params(parametros)
                .query(Long.class).single();
        List<RegistroAuditoria> itens = jdbc.sql("SELECT * FROM registro_auditoria" + condicoes
                        + " ORDER BY id DESC LIMIT :limite OFFSET :salto")
                .params(parametros)
                .param("limite", TAMANHO_PAGINA)
                .param("salto", (long) numero * TAMANHO_PAGINA)
                .query(this::ler).list();
        // A própria consulta à trilha também é auditada.
        gravar(Acao.CONSULTA, "auditoria", null, List.of(), Map.of("filtros", parametros.keySet(), "pagina", numero));
        return new Pagina<>(itens, numero, TAMANHO_PAGINA, total);
    }

    private OffsetDateTime inicioDoDia(LocalDate dia) {
        return dia.atStartOfDay(relogio.getZone()).toOffsetDateTime();
    }

    private RegistroAuditoria ler(ResultSet linha, int numero) throws SQLException {
        Array titulares = linha.getArray("titulares");
        return new RegistroAuditoria(linha.getLong("id"),
                linha.getObject("momento", OffsetDateTime.class).toInstant(),
                linha.getString("usuario"), linha.getString("origem"), linha.getString("acao"),
                linha.getString("recurso"), linha.getObject("recurso_id", UUID.class),
                List.of((UUID[]) titulares.getArray()),
                json.readValue(linha.getString("detalhes"), MAPA));
    }

    /** Formato de vetor do PostgreSQL; identificadores não precisam de escape. */
    private static String vetor(Collection<UUID> titulares) {
        return "{" + String.join(",", titulares.stream().map(UUID::toString).toList()) + "}";
    }

    private static String usuarioAtual() {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        return autenticacao == null ? "sistema" : autenticacao.getName().toLowerCase(Locale.ROOT);
    }

    /** Endereço de quem fez a requisição; nulo no processamento interno, como o de uma carga. */
    private static String origemAtual() {
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes requisicao
                ? requisicao.getRequest().getRemoteAddr() : null;
    }

    /**
     * Filtros da consulta; os nulos são ignorados.
     */
    record Filtro(String usuario, Acao acao, UUID titularId, LocalDate inicio, LocalDate fim, Integer pagina) {
    }
}
