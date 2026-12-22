package br.com.sistemacrmerp.acesso;

import java.util.List;
import java.util.UUID;

/**
 * Planos e patrocinadores que o usuário atual pode ver.
 *
 * @param irrestrito   verdadeiro quando não há restrição; nesse caso, a lista é vazia
 * @param autorizacoes combinações permitidas; basta que uma delas seja atendida
 */
public record Escopo(boolean irrestrito, List<Autorizacao> autorizacoes) {

    public static final Escopo TOTAL = new Escopo(true, List.of());

    /** Verifica se o usuário pode ver as inscrições de um patrocinador em um plano. */
    public boolean permite(UUID planoId, UUID patrocinadorId) {
        return irrestrito || autorizacoes.stream().anyMatch(item -> item.permite(planoId, patrocinadorId));
    }

    /**
     * Combinação de plano e patrocinador. Um campo nulo significa "todos".
     */
    public record Autorizacao(UUID planoId, UUID patrocinadorId) {

        boolean permite(UUID plano, UUID patrocinador) {
            return (planoId == null || planoId.equals(plano))
                    && (patrocinadorId == null || patrocinadorId.equals(patrocinador));
        }
    }
}
