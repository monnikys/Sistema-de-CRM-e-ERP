package br.com.sistemacrmerp.adesao.interno;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

/**
 * Proposta de adesão a um plano, do preenchimento à decisão do fundo.
 */
@Entity
class PropostaAdesao {

    @Id
    @GeneratedValue
    UUID id;
    long numero;
    @ManyToOne(fetch = FetchType.LAZY)
    Oportunidade oportunidade;
    UUID planoId;
    UUID patrocinadorId;
    @Enumerated(EnumType.STRING)
    SituacaoProposta situacao;
    /** Cifrado no banco. Ao definir o CPF, defina também {@link #cpfIndice}. */
    @Convert(converter = ColunaCpfProposta.class)
    @Column(name = "cpf_cifrado")
    String cpf;
    String cpfIndice;
    LocalDate dataNascimento;
    String matricula;
    BigDecimal percentualContribuicao;
    /** Nulo quando a pessoa prefere decidir depois, o que a Lei 14.803/2024 permite. */
    @Enumerated(EnumType.STRING)
    RegimeTributario regimeTributario;
    String regulamento;
    LocalDate dataAssinatura;
    Instant criadaEm;
    String enviadaPor;
    String decididaPor;
    Instant decididaEm;
    /** Motivo da devolução, da recusa ou do cancelamento. */
    String motivo;
}
