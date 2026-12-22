package br.com.sistemacrmerp.estrutura.interno;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

/**
 * Convênio de adesão: vincula um patrocinador ou instituidor a um plano por um período.
 */
@Entity
class ConvenioAdesao {

    @Id
    @GeneratedValue
    UUID id;
    // Carregado junto com o convênio, pois todo uso do convênio precisa do patrocinador.
    @ManyToOne(fetch = FetchType.EAGER)
    Patrocinador patrocinador;
    LocalDate dataInicio;
    LocalDate dataFim;

    boolean abrange(LocalDate data) {
        return !data.isBefore(dataInicio) && (dataFim == null || !data.isAfter(dataFim));
    }
}
