package br.com.sistemacrmerp.pessoas.interno;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

/**
 * Inscrição de uma pessoa em um plano, por um patrocinador. O plano e o patrocinador pertencem
 * ao módulo de estrutura e são referenciados apenas pelo identificador.
 */
@Entity
class Inscricao {

    @Id
    @GeneratedValue
    UUID id;
    UUID planoId;
    UUID patrocinadorId;
    String matricula;
    @Enumerated(EnumType.STRING)
    SituacaoInscricao situacao;
    LocalDate dataInscricao;
}
