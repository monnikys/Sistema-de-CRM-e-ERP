package br.com.sistemacrmerp.atendimento.interno;

import java.time.LocalDate;

/**
 * Natureza do pedido ou da manifestação.
 */
enum TipoAtendimento {
    SOLICITACAO("solicitação"), INFORMACAO("pedido de informação"), RECLAMACAO("reclamação"),
    SUGESTAO("sugestão"), ELOGIO("elogio");

    /** Limite para responder a um pedido de informação (Resolução CNPC 32/2019, art. 10). */
    static final int LIMITE_INFORMACAO_EM_DIAS = 30;

    /** Nome usado nos textos do histórico. */
    final String nome;

    TipoAtendimento(String nome) {
        this.nome = nome;
    }

    /** Prazo do assunto, em dias corridos, reduzido ao limite da norma quando for o caso. */
    LocalDate prazo(LocalDate desde, int diasDoAssunto) {
        return desde.plusDays(this == INFORMACAO ? Math.min(diasDoAssunto, LIMITE_INFORMACAO_EM_DIAS) : diasDoAssunto);
    }

    boolean aceita(LocalDate desde, LocalDate prazo) {
        return this != INFORMACAO || !prazo.isAfter(desde.plusDays(LIMITE_INFORMACAO_EM_DIAS));
    }
}
