package br.com.sistemacrmerp.cobranca.interno;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import br.com.sistemacrmerp.cobranca.interno.Posicao.ExcedenteExcecao;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Cobrança de R$ 1.000,00, com multa de 2% e juros de 1% ao mês, vencida no sábado, 10/01/2026.
 */
class PosicaoTest {

    private static final LocalDate VENCIMENTO = LocalDate.of(2026, 1, 10);

    private final Cobranca cobranca = cobranca();

    @Test
    void naoCobraEncargosAteODiaUtilSeguinte() {
        conferir(VENCIMENTO.plusDays(2), "1000.00", "0", "0");
    }

    @Test
    void depoisDoLimiteContaDesdeOVencimentoOriginal() {
        // Três dias: 1.000 x 1% x 3 / 30.
        conferir(VENCIMENTO.plusDays(3), "1000.00", "20.00", "1.00");
        conferir(VENCIMENTO.plusDays(30), "1000.00", "20.00", "10.00");
    }

    @Test
    void pagaPrimeiroOsJurosDepoisAMultaEOValor() {
        receber(30, "25.00");
        conferir(VENCIMENTO.plusDays(30), "1000.00", "5.00", "0");
        receber(30, "505.00");
        // A multa não se repete, e os juros passam a correr sobre os R$ 500,00 restantes.
        conferir(VENCIMENTO.plusDays(60), "500.00", "0", "5.00");
        receber(60, "505.00");
        conferir(VENCIMENTO.plusDays(90), "0", "0", "0");
        cobranca.recalcular();
        assertThat(cobranca.situacao).isEqualTo(SituacaoCobranca.PAGA);
        assertThat(cobranca.dataQuitacao).isEqualTo(VENCIMENTO.plusDays(60));
    }

    @Test
    void pagamentoParcialEmDiaReduzABaseDaMulta() {
        receber(0, "600.00");
        conferir(VENCIMENTO.plusDays(30), "400.00", "8.00", "4.00");
    }

    @Test
    void pagarSoOValorOriginalEmAtrasoDeixaSaldo() {
        receber(30, "1000.00");
        cobranca.recalcular();
        assertThat(cobranca.situacao).isEqualTo(SituacaoCobranca.ABERTA);
        assertThat(cobranca.saldo).isEqualByComparingTo("30.00");
    }

    @Test
    void aAtualizacaoEntraNaBaseDosEncargos() {
        cobranca.atualizacao = new BigDecimal("100.00");
        conferir(VENCIMENTO.plusDays(30), "1100.00", "22.00", "11.00");
    }

    @Test
    void recusaMaisQueODevidoNaData() {
        receber(30, "1030.01");
        assertThatExceptionOfType(ExcedenteExcecao.class).isThrownBy(cobranca::recalcular)
                .satisfies(excecao -> assertThat(excecao.devido).isEqualByComparingTo("1030.00"));
    }

    private void conferir(LocalDate data, String principal, String multa, String juros) {
        Posicao posicao = cobranca.posicao(data);
        assertThat(posicao.principal()).as("principal").isEqualByComparingTo(principal);
        assertThat(posicao.multa()).as("multa").isEqualByComparingTo(multa);
        assertThat(posicao.juros()).as("juros").isEqualByComparingTo(juros);
    }

    private void receber(int dias, String valor) {
        Recebimento recebimento = new Recebimento();
        recebimento.data = VENCIMENTO.plusDays(dias);
        recebimento.valor = new BigDecimal(valor);
        recebimento.registradoEm = Instant.EPOCH.plusSeconds(cobranca.recebimentos.size());
        cobranca.recebimentos.add(recebimento);
    }

    private static Cobranca cobranca() {
        RegraCobranca regra = new RegraCobranca();
        regra.multaPercentual = new BigDecimal("2.00");
        regra.jurosMensal = new BigDecimal("1.00");
        regra.diasNotificacao = 30;
        Cobranca cobranca = new Cobranca();
        cobranca.composicao = new Composicao(new BigDecimal("400.00"), new BigDecimal("400.00"),
                new BigDecimal("150.00"), new BigDecimal("50.00"));
        cobranca.aplicar(regra, VENCIMENTO);
        return cobranca;
    }
}
