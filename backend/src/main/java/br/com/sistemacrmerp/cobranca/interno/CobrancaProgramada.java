package br.com.sistemacrmerp.cobranca.interno;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

/**
 * Valor cobrado todo mês de um participante, em uma de suas inscrições.
 */
@Entity
class CobrancaProgramada {

    @Id
    @GeneratedValue
    UUID id;
    UUID pessoaId;
    UUID planoId;
    UUID patrocinadorId;
    @Embedded
    Composicao composicao;
    /** Primeiro dia da primeira competência. */
    LocalDate inicio;
    /** Primeiro dia da última competência; nulo quando não há término previsto. */
    LocalDate fim;
    @Version
    long versao;
}
