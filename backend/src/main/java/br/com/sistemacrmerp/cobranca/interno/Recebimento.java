package br.com.sistemacrmerp.cobranca.interno;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/**
 * Valor recebido. Só o estorno pode ser gravado depois; o banco recusa qualquer outra alteração.
 */
@Entity
class Recebimento {

    @Id
    @GeneratedValue
    UUID id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(updatable = false)
    Cobranca cobranca;
    @Column(updatable = false)
    LocalDate data;
    @Column(updatable = false)
    BigDecimal valor;
    @Enumerated(EnumType.STRING)
    @Column(updatable = false)
    MeioRecebimento meio;
    @Column(updatable = false)
    String identificacao;
    @Column(updatable = false)
    String registradoPor;
    @Column(updatable = false)
    Instant registradoEm;
    String estornadoPor;
    Instant estornadoEm;
}
