package br.com.sistemacrmerp.cobranca.interno;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

/**
 * Vencimento, encargos e prazos de notificação de um plano, conforme o regulamento.
 */
@Entity
class RegraCobranca {

    @Id
    UUID planoId;
    int diaVencimento;
    boolean mesSeguinte;
    BigDecimal multaPercentual;
    BigDecimal jurosMensal;
    int diasNotificacao;
    int diasRegularizacao;
    /** Nula até a primeira gravação, pois o identificador vem do plano. */
    @Version
    Long versao;

    LocalDate vencimento(YearMonth competencia) {
        return competencia.plusMonths(mesSeguinte ? 1 : 0).atDay(diaVencimento);
    }
}
