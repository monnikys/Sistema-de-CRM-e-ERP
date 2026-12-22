package br.com.sistemacrmerp.privacidade.interno;

enum SituacaoPedido {
    ABERTO, EM_ANALISE, ATENDIDO, RECUSADO;

    boolean concluido() {
        return this == ATENDIDO || this == RECUSADO;
    }
}
