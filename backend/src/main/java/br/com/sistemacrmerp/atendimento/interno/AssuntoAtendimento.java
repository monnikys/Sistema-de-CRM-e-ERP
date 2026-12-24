package br.com.sistemacrmerp.atendimento.interno;

import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

/**
 * Assunto usado para classificar os atendimentos e definir o prazo de resposta.
 */
@Entity
class AssuntoAtendimento {

    @Id
    @GeneratedValue
    UUID id;
    String nome;
    int prazoDias;
    boolean ativo;
    @Version
    long versao;
}
