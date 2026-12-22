package br.com.sistemacrmerp.auditoria.interno;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Registro da trilha, como devolvido pela API.
 */
record RegistroAuditoria(long id, Instant momento, String usuario, String origem, String acao, String recurso,
        UUID recursoId, List<UUID> titulares, Map<String, Object> detalhes) {
}
