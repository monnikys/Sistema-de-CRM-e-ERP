package br.com.sistemacrmerp.atendimento.interno;

/**
 * O que aconteceu em cada registro do histórico.
 * A equipe inclui só anotações e contatos; os demais são automáticos.
 */
enum TipoAndamento {
    ANOTACAO, CONTATO, ENCAMINHAMENTO, ESPERA, RETOMADA, CLASSIFICACAO, PRAZO, CONCLUSAO, REABERTURA
}
