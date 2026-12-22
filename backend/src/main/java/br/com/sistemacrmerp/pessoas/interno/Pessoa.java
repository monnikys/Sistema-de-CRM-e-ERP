package br.com.sistemacrmerp.pessoas.interno;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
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
    /** Cifrado no banco. Ao definir o CPF, defina também {@link #cpfIndice}. */
    @Convert(converter = ColunasCifradas.ColunaCpf.class)
    @Column(name = "cpf_cifrado")
    String cpf;
    /** Resumo do CPF com chave própria, usado na pesquisa e para impedir duplicidade. */
    String cpfIndice;
    String nome;
    LocalDate dataNascimento;
    String email;
    String telefone;
    /** Código do banco com três dígitos; nulo quando não há dados bancários. */
    String banco;
    @Convert(converter = ColunasCifradas.ColunaAgencia.class)
    @Column(name = "agencia_cifrada")
    String agencia;
    @Convert(converter = ColunasCifradas.ColunaConta.class)
    @Column(name = "conta_cifrada")
    String conta;
    @Version
    long versao;

    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "pessoa_id", nullable = false, updatable = false)
    @OrderBy("dataInscricao")
    List<Inscricao> inscricoes = new ArrayList<>();
}
