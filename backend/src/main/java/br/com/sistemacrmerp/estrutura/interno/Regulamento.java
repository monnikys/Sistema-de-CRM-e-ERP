package br.com.sistemacrmerp.estrutura.interno;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

/**
 * Regulamento de um plano, válido do início da vigência até a véspera do regulamento seguinte.
 */
@Entity
class Regulamento {

    @Id
    @GeneratedValue
    UUID id;
    String identificacao;
    LocalDate inicioVigencia;
}
