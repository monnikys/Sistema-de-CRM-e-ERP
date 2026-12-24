package br.com.sistemacrmerp.adesao.interno;

/**
 * Etapa da pessoa no funil. As três primeiras são escolhidas pela equipe; as demais resultam da proposta
 * ou do registro da perda.
 */
enum Etapa {
    NOVA, CONTATADA, INTERESSADA, EM_PROPOSTA, ADERIU, PERDIDA;

    boolean encerrada() {
        return this == ADERIU || this == PERDIDA;
    }

    boolean manual() {
        return this == NOVA || this == CONTATADA || this == INTERESSADA;
    }
}
