package br.com.sistemacrmerp.privacidade.interno;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

/**
 * Pedido de um titular sobre os próprios dados, do registro à resposta.
 */
@Entity
class PedidoTitular {

    @Id
    @GeneratedValue
    UUID id;
    long numero;
    UUID pessoaId;
    @Enumerated(EnumType.STRING)
    TipoPedido tipo;
    @Enumerated(EnumType.STRING)
    SituacaoPedido situacao;
    String descricao;
    LocalDate dataPedido;
    LocalDate prazo;
    LocalDate dataConclusao;
    String resposta;
    @Version
    long versao;
}
