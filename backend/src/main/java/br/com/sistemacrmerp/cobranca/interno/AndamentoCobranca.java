package br.com.sistemacrmerp.cobranca.interno;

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
 * Registro do histórico de uma cobrança. Não pode ser alterado nem apagado.
 */
@Entity
class AndamentoCobranca {

    @Id
    @GeneratedValue
    UUID id;
    @ManyToOne(fetch = FetchType.LAZY)
    Cobranca cobranca;
    int ordem;
    @Enumerated(EnumType.STRING)
    TipoAndamentoCobranca tipo;
    String descricao;
    String autor;
    Instant momento;
}
