package br.com.sistemacrmerp.adesao.interno;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

/**
 * Contato feito ou previsto com uma pessoa, ou tarefa relacionada a ela.
 */
@Entity
class Atividade {

    @Id
    @GeneratedValue
    UUID id;
    @ManyToOne(fetch = FetchType.LAZY)
    Oportunidade oportunidade;
    @Enumerated(EnumType.STRING)
    TipoAtividade tipo;
    String descricao;
    LocalDate data;
    String criadaPor;
    /** Nulo enquanto a atividade estiver pendente. */
    Instant concluidaEm;
    String concluidaPor;
    String resultado;
}
