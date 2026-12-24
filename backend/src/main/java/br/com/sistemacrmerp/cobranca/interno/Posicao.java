package br.com.sistemacrmerp.cobranca.interno;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * O que falta pagar de uma cobrança em uma data, e como cada recebimento foi distribuído.
 *
 * <p>Regras do cálculo:
 * <ul>
 * <li>até o limite de pagamento, que é o vencimento ou o dia útil seguinte, não há encargos;
 * <li>depois dele, a multa incide uma única vez sobre o valor não pago, e os juros simples correm por
 * dia, com mês de 30 dias, desde o vencimento original;
 * <li>cada recebimento paga primeiro os juros, depois a multa e, por fim, o valor cobrado (art. 354 do
 * Código Civil, que manda começar pelos juros).
 * </ul>
 */
record Posicao(BigDecimal principal, BigDecimal multa, BigDecimal juros, List<Rateio> rateios) {

    private static final BigDecimal CEM = new BigDecimal(100);
    private static final BigDecimal MES_EM_PERCENTUAL = new BigDecimal(3000);

    /** Partes de um recebimento, na ordem em que os recebimentos ocorreram. */
    record Rateio(Recebimento recebimento, BigDecimal principal, BigDecimal multa, BigDecimal juros) {
    }

    BigDecimal total() {
        return principal.add(multa).add(juros);
    }

    /**
     * @param recebimentos recebimentos válidos, em ordem de data
     * @throws ExcedenteExcecao se algum recebimento passar do devido na data dele
     */
    static Posicao calcular(Cobranca cobranca, List<Recebimento> recebimentos, LocalDate data) {
        Conta conta = new Conta(cobranca);
        List<Rateio> rateios = new ArrayList<>();
        for (Recebimento recebimento : recebimentos) {
            // Um recebimento posterior à data pedida ainda não existia nela.
            if (!recebimento.data.isAfter(data)) {
                rateios.add(conta.receber(recebimento));
            }
        }
        conta.avancar(data);
        return new Posicao(conta.principal, conta.multa, conta.juros, List.copyOf(rateios));
    }

    /** Indica um recebimento maior que o devido. */
    static class ExcedenteExcecao extends RuntimeException {

        final transient Recebimento recebimento;
        final BigDecimal devido;

        ExcedenteExcecao(Recebimento recebimento, BigDecimal devido) {
            super("Recebimento maior que o valor devido.");
            this.recebimento = recebimento;
            this.devido = devido;
        }
    }

    /** Percorre os recebimentos no tempo, acumulando os encargos. */
    private static final class Conta {

        private final Cobranca cobranca;
        private BigDecimal principal;
        private BigDecimal multa = BigDecimal.ZERO;
        private BigDecimal juros = BigDecimal.ZERO;
        private boolean multada;
        private LocalDate jurosAte;

        Conta(Cobranca cobranca) {
            this.cobranca = cobranca;
            this.principal = cobranca.valor();
            this.jurosAte = cobranca.vencimento;
        }

        void avancar(LocalDate data) {
            if (!data.isAfter(cobranca.limitePagamento) || !data.isAfter(jurosAte)) {
                return;
            }
            if (!multada) {
                multa = principal.multiply(cobranca.multaPercentual).divide(CEM, 2, RoundingMode.HALF_UP);
                multada = true;
            }
            BigDecimal dias = BigDecimal.valueOf(ChronoUnit.DAYS.between(jurosAte, data));
            juros = juros.add(principal.multiply(cobranca.jurosMensal).multiply(dias)
                    .divide(MES_EM_PERCENTUAL, 2, RoundingMode.HALF_UP));
            jurosAte = data;
        }

        Rateio receber(Recebimento recebimento) {
            avancar(recebimento.data);
            BigDecimal devido = principal.add(multa).add(juros);
            if (recebimento.valor.compareTo(devido) > 0) {
                throw new ExcedenteExcecao(recebimento, devido);
            }
            BigDecimal paraJuros = recebimento.valor.min(juros);
            BigDecimal paraMulta = recebimento.valor.subtract(paraJuros).min(multa);
            BigDecimal paraPrincipal = recebimento.valor.subtract(paraJuros).subtract(paraMulta);
            juros = juros.subtract(paraJuros);
            multa = multa.subtract(paraMulta);
            principal = principal.subtract(paraPrincipal);
            return new Rateio(recebimento, paraPrincipal, paraMulta, paraJuros);
        }
    }
}
