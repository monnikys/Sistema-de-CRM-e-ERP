package br.com.sistemacrmerp.atendimento.interno;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Version;

/**
 * Pedido ou manifestação recebida pelo fundo, do registro à resposta.
 */
@Entity
class Atendimento {

    @Id
    @GeneratedValue
    UUID id;
    /** Ano e número sequencial, como em 2026.000123. */
    String protocolo;
    /** Nulo quando a pessoa atendida não tem cadastro. */
    UUID pessoaId;
    /** Nome da pessoa atendida na data do registro. */
    String nome;
    String representante;
    String email;
    String telefone;
    /** Nulo, junto com o patrocinador, quando o assunto não é de um plano específico. */
    UUID planoId;
    UUID patrocinadorId;
    @Enumerated(EnumType.STRING)
    TipoAtendimento tipo;
    @Enumerated(EnumType.STRING)
    Canal canal;
    /** Carregado junto: os campos são lidos diretamente, o que não funciona com carga sob demanda. */
    @ManyToOne(fetch = FetchType.EAGER)
    AssuntoAtendimento assunto;
    String descricao;
    @Enumerated(EnumType.STRING)
    Situacao situacao;
    /** Login de quem cuida do atendimento. */
    String responsavel;
    LocalDate recebidoEm;
    /** Início da contagem do prazo: o recebimento ou a última reabertura. */
    LocalDate prazoDesde;
    LocalDate prazo;
    @Enumerated(EnumType.STRING)
    Resultado resultado;
    String resposta;
    LocalDate dataConclusao;
    String criadoPor;
    Instant criadoEm;
    /** Muda a cada gravação, inclusive de andamentos; por isso, também avança a versão. */
    Instant atualizadoEm;
    @Version
    long versao;

    @OneToMany(mappedBy = "atendimento", cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @OrderBy("ordem")
    List<AndamentoAtendimento> andamentos = new ArrayList<>();
}
