package br.com.sistemacrmerp.atendimento.interno;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

/**
 * Registro do histórico de um atendimento. Não pode ser alterado nem apagado.
 */
@Entity
class AndamentoAtendimento {

    @Id
    @GeneratedValue
    UUID id;
    @ManyToOne(fetch = FetchType.LAZY)
    Atendimento atendimento;
    int ordem;
    @Enumerated(EnumType.STRING)
    TipoAndamento tipo;
    String descricao;
    String autor;
    Instant momento;
}
