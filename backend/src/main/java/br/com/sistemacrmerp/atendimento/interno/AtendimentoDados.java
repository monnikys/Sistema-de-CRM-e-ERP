package br.com.sistemacrmerp.atendimento.interno;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Formatos de entrada e saída da API de atendimento. Em toda alteração, {@code versao} é a lida pelo usuário.
 */
final class AtendimentoDados {

    private AtendimentoDados() {
    }

    record AssuntoEntrada(
            @NotBlank @Size(max = 100) String nome,
            @NotNull @Min(1) @Max(180) Integer prazoDias,
            @NotNull Boolean ativo,
            Long versao) {
    }

    record AssuntoSaida(UUID id, String nome, int prazoDias, boolean ativo, long versao) {
    }

    /**
     * O texto, que pode ser o protocolo ou parte do nome, vai no corpo da requisição para não aparecer
     * em logs de acesso. Sem situação informada, vale o que ainda não foi concluído.
     */
    record PesquisaEntrada(@Size(max = 200) String texto, Situacao situacao, UUID assuntoId, TipoAtendimento tipo,
            Boolean somenteMeus, Boolean somenteAtrasados, @Min(0) Integer pagina) {
    }

    /**
     * Informe a pessoa cadastrada ou, se não houver cadastro, o nome. Com a resposta preenchida, o
     * atendimento já nasce concluído. Sem responsável informado, vale quem registra.
     */
    record AtendimentoEntrada(
            UUID pessoaId,
            @Size(max = 200) String nome,
            @Size(max = 200) String representante,
            @Email @Size(max = 254) String email,
            @Size(max = 20) String telefone,
            UUID planoId,
            UUID patrocinadorId,
            @NotNull TipoAtendimento tipo,
            @NotNull Canal canal,
            @NotNull UUID assuntoId,
            @NotBlank @Size(max = 4000) String descricao,
            @NotNull LocalDate recebidoEm,
            @Size(max = 255) String responsavel,
            @Size(max = 4000) String resposta) {
    }

    /** Anotação interna ou contato feito com a pessoa. */
    record AndamentoEntrada(@NotNull Boolean contato, @NotBlank @Size(max = 4000) String descricao) {
    }

    record EncaminhamentoEntrada(@NotBlank @Size(max = 255) String responsavel,
            @NotBlank @Size(max = 1000) String motivo, Long versao) {
    }

    /** Passa a aguardar a pessoa atendida ou retoma o atendimento. */
    record EsperaEntrada(@NotNull Boolean aguardando, @NotBlank @Size(max = 1000) String motivo, Long versao) {
    }

    record ClassificacaoEntrada(@NotNull TipoAtendimento tipo, @NotNull UUID assuntoId, Long versao) {
    }

    record PrazoEntrada(@NotNull LocalDate prazo, @NotBlank @Size(max = 1000) String motivo, Long versao) {
    }

    record ConclusaoEntrada(@NotNull Resultado resultado, @NotBlank @Size(max = 4000) String resposta,
            Long versao) {
    }

    record ReaberturaEntrada(@NotBlank @Size(max = 1000) String motivo, Long versao) {
    }

    record AtendimentoResumo(UUID id, String protocolo, UUID pessoaId, String nome, String assunto,
            TipoAtendimento tipo, Situacao situacao, Resultado resultado, String responsavel, LocalDate recebidoEm,
            LocalDate prazo, boolean atrasado, LocalDate dataConclusao) {
    }

    record AtendimentoSaida(UUID id, String protocolo, UUID pessoaId, String nome, String representante,
            String email, String telefone, UUID planoId, String plano, String patrocinador, TipoAtendimento tipo,
            Canal canal, UUID assuntoId, String assunto, String descricao, Situacao situacao, String responsavel,
            LocalDate recebidoEm, LocalDate prazo, LocalDate limitePrazo, boolean atrasado, Resultado resultado,
            String resposta, LocalDate dataConclusao, String criadoPor, Instant criadoEm, long versao,
            List<AndamentoSaida> andamentos) {
    }

    record AndamentoSaida(TipoAndamento tipo, String descricao, String autor, Instant momento) {
    }

    /** Pendências de hoje e resultado dos últimos 30 dias, conforme o que o usuário pode ver. */
    record PainelSaida(long pendentes, long atrasados, long vencemEmBreve, long concluidos, long concluidosNoPrazo,
            List<PainelAssunto> assuntos) {
    }

    record PainelAssunto(UUID assuntoId, String assunto, long pendentes, long atrasados, long vencemEmBreve) {
    }
}
