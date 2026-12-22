package br.com.sistemacrmerp.pessoas.interno;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Version;

/**
 * Pessoa única no fundo, com uma inscrição para cada plano e patrocinador.
 */
@Entity
class Pessoa {

    @Id
    @GeneratedValue
    UUID id;
    String cpf;
    String nome;
    LocalDate dataNascimento;
    String email;
    String telefone;
    @Version
    long versao;

    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "pessoa_id", nullable = false, updatable = false)
    @OrderBy("dataInscricao")
    List<Inscricao> inscricoes = new ArrayList<>();
}
