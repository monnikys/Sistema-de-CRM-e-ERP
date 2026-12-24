package br.com.sistemacrmerp.adesao.interno;

/**
 * Situação de uma proposta de adesão.
 */
enum SituacaoProposta {
    EM_PREENCHIMENTO, EM_ANALISE, APROVADA, RECUSADA, CANCELADA;

    boolean emAndamento() {
        return this == EM_PREENCHIMENTO || this == EM_ANALISE;
    }
}
