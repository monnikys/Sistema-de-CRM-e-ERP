package br.com.sistemacrmerp.cobranca;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

/**
 * Interface pública do módulo de cobrança, usada pelos demais módulos. Não aplica a restrição por plano
 * e patrocinador nem registra auditoria: quem a usa responde por isso.
 */
public interface ConsultaCobranca {

    /** Reúne o que foi cobrado de uma pessoa, para atender a um pedido do titular. */
    CobrancasTitular porPessoa(UUID pessoaId);

    record CobrancasTitular(List<ProgramadaTitular> programadas, List<CobrancaTitular> cobrancas) {
    }

    record ProgramadaTitular(String plano, BigDecimal valor, YearMonth inicio, YearMonth fim) {
    }

    record CobrancaTitular(long numero, String plano, YearMonth competencia, BigDecimal valor, LocalDate vencimento,
            String situacao, BigDecimal saldo, String descricao, LocalDate notificadaEm,
            List<RecebimentoTitular> recebimentos, List<AndamentoTitular> andamentos) {
    }

    record RecebimentoTitular(LocalDate data, BigDecimal valor, String meio, String identificacao,
            boolean estornado) {
    }

    record AndamentoTitular(Instant momento, String tipo, String descricao) {
    }
}
