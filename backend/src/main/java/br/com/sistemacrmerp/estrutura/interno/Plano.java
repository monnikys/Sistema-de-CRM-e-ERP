package br.com.sistemacrmerp.estrutura.interno;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Version;

/**
 * Plano de benefícios, com seus regulamentos e convênios de adesão.
 */
@Entity
class Plano {

    @Id
    @GeneratedValue
    UUID id;
    String cnpb;
    String nome;
    @Enumerated(EnumType.STRING)
    Modalidade modalidade;
    @Enumerated(EnumType.STRING)
    SituacaoPlano situacao;
    LocalDate dataInicio;
    /** Data em que o plano deixou de aceitar novas adesões; nula enquanto estiver ativo. */
    LocalDate dataFechamento;
    @Version
    long versao;

    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "plano_id", nullable = false, updatable = false)
    @OrderBy("inicioVigencia")
    List<Regulamento> regulamentos = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "plano_id", nullable = false, updatable = false)
    @OrderBy("dataInicio")
    List<ConvenioAdesao> convenios = new ArrayList<>();
}
