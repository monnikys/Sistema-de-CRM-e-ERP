package br.com.sistemacrmerp.cobranca.interno;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Version;

/**
 * Valor devido ao fundo por um participante ou por um patrocinador, em uma competência.
 */
@Entity
class Cobranca {

    @Id
    @GeneratedValue
    UUID id;
    long numero;
    /** Nulo nas cobranças feitas à mão. */
    UUID programadaId;
    /** Nulo quando quem deve é o patrocinador. */
    UUID pessoaId;
    String nome;
    UUID planoId;
    UUID patrocinadorId;
    LocalDate competencia;
    @Embedded
    Composicao composicao;
    BigDecimal atualizacao = BigDecimal.ZERO;
    String descricao;
    LocalDate vencimento;
    LocalDate limitePagamento;
    BigDecimal multaPercentual;
    BigDecimal jurosMensal;
    LocalDate notificarEm;
    int diasRegularizacao;
    LocalDate notificadaEm;
    LocalDate regularizarAte;
    @Enumerated(EnumType.STRING)
    SituacaoCobranca situacao = SituacaoCobranca.ABERTA;
    /** Valor não pago, sem multa nem juros. */
    BigDecimal saldo;
    LocalDate dataQuitacao;
    String criadaPor;
    Instant criadaEm;
    /** Muda a cada gravação, inclusive de recebimentos; por isso, também avança a versão. */
    Instant atualizadaEm;
    @Version
    long versao;

    @OneToMany(mappedBy = "cobranca", cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @OrderBy("data, registradoEm")
    List<Recebimento> recebimentos = new ArrayList<>();

    @OneToMany(mappedBy = "cobranca", cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @OrderBy("ordem")
    List<AndamentoCobranca> andamentos = new ArrayList<>();

    /** Valor cobrado, com a atualização e sem os encargos. */
    BigDecimal valor() {
        return composicao.total().add(atualizacao);
    }

    /** Copia as condições do plano, que passam a valer para esta cobrança. */
    void aplicar(RegraCobranca regra, LocalDate novoVencimento) {
        vencimento = novoVencimento;
        limitePagamento = DiasUteis.ajustar(novoVencimento);
        multaPercentual = regra.multaPercentual;
        jurosMensal = regra.jurosMensal;
        notificarEm = limitePagamento.plusDays(regra.diasNotificacao);
        diasRegularizacao = regra.diasRegularizacao;
        saldo = valor();
    }

    boolean vencida(LocalDate hoje) {
        return situacao == SituacaoCobranca.ABERTA && limitePagamento.isBefore(hoje);
    }

    /** Recebimentos não estornados, pela data do pagamento. */
    List<Recebimento> recebimentosValidos() {
        return recebimentos.stream().filter(item -> item.estornadoEm == null)
                .sorted(Comparator.comparing((Recebimento item) -> item.data)
                        .thenComparing(item -> item.registradoEm)).toList();
    }

    Posicao posicao(LocalDate data) {
        return Posicao.calcular(this, recebimentosValidos(), data);
    }

    /** Refaz o saldo e a situação a partir dos recebimentos válidos. */
    void recalcular() {
        List<Recebimento> validos = recebimentosValidos();
        LocalDate ultimo = validos.isEmpty() ? vencimento : validos.getLast().data;
        saldo = Posicao.calcular(this, validos, ultimo).principal();
        boolean paga = saldo.signum() == 0;
        situacao = paga ? SituacaoCobranca.PAGA : SituacaoCobranca.ABERTA;
        dataQuitacao = paga ? ultimo : null;
    }
}
