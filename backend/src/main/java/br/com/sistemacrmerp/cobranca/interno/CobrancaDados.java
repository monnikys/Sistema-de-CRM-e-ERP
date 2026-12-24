package br.com.sistemacrmerp.cobranca.interno;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Formatos de entrada e saída da API de cobrança. Em toda alteração, {@code versao} é a lida pelo usuário.
 */
final class CobrancaDados {

    private CobrancaDados() {
    }

    record RegraEntrada(
            @NotNull @Min(1) @Max(28) Integer diaVencimento,
            @NotNull Boolean mesSeguinte,
            @NotNull @DecimalMin("0") @DecimalMax("20") @Digits(integer = 2, fraction = 2) BigDecimal multaPercentual,
            @NotNull @DecimalMin("0") @DecimalMax("10") @Digits(integer = 2, fraction = 2) BigDecimal jurosMensal,
            @NotNull @Min(1) @Max(180) Integer diasNotificacao,
            @NotNull @Min(1) @Max(180) Integer diasRegularizacao,
            Long versao) {
    }

    record RegraSaida(UUID planoId, int diaVencimento, boolean mesSeguinte, BigDecimal multaPercentual,
            BigDecimal jurosMensal, int diasNotificacao, int diasRegularizacao, long versao) {
    }

    /** Na alteração, a pessoa e a inscrição não mudam. */
    record ProgramadaEntrada(@NotNull UUID pessoaId, @NotNull UUID planoId, @NotNull UUID patrocinadorId,
            @NotNull @Valid Composicao composicao, @NotNull YearMonth inicio, YearMonth fim, Long versao) {
    }

    record ProgramadaSaida(UUID id, UUID pessoaId, UUID planoId, String plano, UUID patrocinadorId,
            String patrocinador, Composicao composicao, BigDecimal valor, YearMonth inicio, YearMonth fim,
            long versao) {
    }

    /** Com {@code simular}, nada é gravado: serve para conferir os totais antes de gerar. */
    record GeracaoEntrada(@NotNull UUID planoId, @NotNull YearMonth competencia, @NotNull Boolean simular) {
    }

    /**
     * @param existentes  programações que já tinham cobrança na competência
     * @param semInscricao programações de quem foi desligado do plano, que não são cobradas
     */
    record GeracaoSaida(boolean simulada, YearMonth competencia, LocalDate vencimento, int quantidade,
            BigDecimal valor, int existentes, int semInscricao) {
    }

    /** Sem pessoa, a cobrança é do patrocinador. Sem vencimento, vale o da regra do plano. */
    record CobrancaEntrada(UUID pessoaId, @NotNull UUID planoId, @NotNull UUID patrocinadorId,
            @NotNull YearMonth competencia, @NotNull @Valid Composicao composicao, LocalDate vencimento,
            @Size(max = 500) String descricao) {
    }

    /**
     * O texto, que pode ser o número ou parte do nome, vai no corpo da requisição para não aparecer em
     * logs de acesso. Sem situação informada, vale o que está em aberto.
     */
    record PesquisaCobranca(@Size(max = 200) String texto, SituacaoCobranca situacao, UUID planoId,
            YearMonth competencia, Boolean somenteVencidas, Boolean somenteANotificar, @Min(0) Integer pagina) {
    }

    record ContatoEntrada(@NotBlank @Size(max = 1000) String descricao) {
    }

    record NotificacaoEntrada(@NotNull LocalDate data, @NotBlank @Size(max = 1000) String descricao, Long versao) {
    }

    record AtualizacaoEntrada(@NotNull @DecimalMin("0") @Digits(integer = 12, fraction = 2) BigDecimal valor,
            @NotBlank @Size(max = 1000) String motivo, Long versao) {
    }

    record RecebimentoEntrada(@NotNull LocalDate data,
            @NotNull @DecimalMin("0.01") @Digits(integer = 13, fraction = 2) BigDecimal valor,
            @NotNull MeioRecebimento meio, @Size(max = 100) String identificacao, Long versao) {
    }

    record MotivoEntrada(@NotBlank @Size(max = 1000) String motivo, Long versao) {
    }

    record CobrancaResumo(UUID id, long numero, UUID pessoaId, String nome, String plano, YearMonth competencia,
            BigDecimal valor, LocalDate vencimento, SituacaoCobranca situacao, BigDecimal saldo, boolean vencida,
            LocalDate notificadaEm) {
    }

    /** {@code devido} é o valor para quitar hoje; nulo quando não há o que pagar. */
    record CobrancaSaida(UUID id, long numero, boolean programada, UUID pessoaId, String nome, String plano,
            String patrocinador, YearMonth competencia, Composicao composicao, BigDecimal atualizacao,
            BigDecimal valor, String descricao, LocalDate vencimento, LocalDate limitePagamento,
            BigDecimal multaPercentual, BigDecimal jurosMensal, SituacaoCobranca situacao, boolean vencida,
            LocalDate dataQuitacao, LocalDate notificarEm, LocalDate notificadaEm, LocalDate regularizarAte,
            DevidoSaida devido, String criadaPor, Instant criadaEm, long versao, List<RecebimentoSaida> recebimentos,
            List<AndamentoSaida> andamentos) {
    }

    record DevidoSaida(BigDecimal principal, BigDecimal multa, BigDecimal juros, BigDecimal total) {
    }

    /** A divisão entre principal, multa e juros é nula nos recebimentos estornados. */
    record RecebimentoSaida(UUID id, LocalDate data, BigDecimal valor, MeioRecebimento meio, String identificacao,
            BigDecimal principal, BigDecimal multa, BigDecimal juros, String registradoPor, boolean estornado) {
    }

    record AndamentoSaida(TipoAndamentoCobranca tipo, String descricao, String autor, Instant momento) {
    }

    /** Valores sem multa nem juros, conforme o que o usuário pode ver. */
    record PainelSaida(Total aVencer, Total vencidas, Total ate30Dias, Total ate60Dias, Total ate90Dias,
            Total acima90Dias, long aNotificar, BigDecimal recebidoNoMes) {
    }

    record Total(long quantidade, BigDecimal saldo) {
    }

    /** Débitos vencidos de uma pessoa ou de um patrocinador em um plano. */
    record DevedorSaida(UUID pessoaId, String nome, UUID planoId, String plano, UUID patrocinadorId,
            String patrocinador, long quantidade, BigDecimal saldo, LocalDate vencidaDesde, long semNotificacao,
            long regularizacaoVencida) {
    }
}
