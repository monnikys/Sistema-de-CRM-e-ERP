package br.com.sistemacrmerp.cobranca.interno;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class DiasUteisTest {

    @ParameterizedTest
    @CsvSource({"2024-03-31", "2025-04-20", "2026-04-05", "2027-03-28", "2038-04-25"})
    void calculaAPascoa(LocalDate pascoa) {
        assertThat(DiasUteis.pascoa(pascoa.getYear())).isEqualTo(pascoa);
    }

    @ParameterizedTest(name = "{0}: paga até {1}")
    @CsvSource({
            "2026-01-05, 2026-01-05",
            "2026-01-10, 2026-01-12",
            // Carnaval: do sábado à Quarta-feira de Cinzas.
            "2026-02-14, 2026-02-18",
            "2026-04-03, 2026-04-06",
            "2026-06-04, 2026-06-05",
            // Natal na sexta-feira.
            "2026-12-25, 2026-12-28"})
    void ajustaParaODiaUtilSeguinte(LocalDate vencimento, LocalDate limite) {
        assertThat(DiasUteis.ajustar(vencimento)).isEqualTo(limite);
    }

    @Test
    void reconheceAConscienciaNegraComoFeriadoNacional() {
        assertThat(DiasUteis.util(LocalDate.of(2026, 11, 20))).isFalse();
    }
}
