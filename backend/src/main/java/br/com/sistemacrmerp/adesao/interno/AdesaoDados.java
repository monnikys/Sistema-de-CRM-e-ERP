package br.com.sistemacrmerp.adesao.interno;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.com.sistemacrmerp.comum.CpfValido;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

/**
 * Formatos de entrada e saída da API de adesão. O CPF nunca é devolvido por completo.
 *
 * <p>Em toda alteração, {@code versao} é a da oportunidade lida pelo usuário.
 */
final class AdesaoDados {

    private AdesaoDados() {
    }

    /** O nome pesquisado vai no corpo da requisição, para não aparecer em logs de acesso. */
    record PesquisaEntrada(@Size(max = 200) String texto, UUID planoId, Etapa etapa, Boolean somenteMinhas,
            @Min(0) Integer pagina) {
    }

    /** Sem responsável informado, vale quem cadastra. */
    record OportunidadeEntrada(
            @NotBlank @Size(max = 200) String nome,
            @Email @Size(max = 254) String email,
            @Size(max = 20) String telefone,
            @NotNull UUID planoId,
            @NotNull UUID patrocinadorId,
            @NotNull Origem origem,
            @Size(max = 255) String responsavel,
            Long versao) {
    }

    record EtapaEntrada(@NotNull Etapa etapa, MotivoPerda motivo, Long versao) {
    }

    /** Uma atividade já concluída registra um contato feito; as demais ficam na agenda. */
    record AtividadeEntrada(
            @NotNull TipoAtividade tipo,
            @NotBlank @Size(max = 1000) String descricao,
            @NotNull LocalDate data,
            @NotNull Boolean concluida) {
    }

    record ConclusaoEntrada(@Size(max = 1000) String resultado) {
    }

    /** O CPF é obrigatório na inclusão; na alteração, nulo mantém o que já está gravado. */
    record PropostaEntrada(
            @CpfValido String cpf,
            @NotNull @Past LocalDate dataNascimento,
            @NotBlank @Size(max = 30) String matricula,
            @DecimalMin("0.01") @DecimalMax("100") @Digits(integer = 3, fraction = 2)
            BigDecimal percentualContribuicao,
            RegimeTributario regimeTributario,
            Long versao) {
    }

    record EnvioEntrada(@NotNull LocalDate dataAssinatura, @NotNull Boolean documentosEntregues, Long versao) {
    }

    record DecisaoEntrada(
            @NotNull Decisao decisao,
            LocalDate dataInscricao,
            @Size(max = 1000) String motivo,
            Long versao) {
    }

    record CancelamentoEntrada(@NotBlank @Size(max = 1000) String motivo, Long versao) {
    }

    record OportunidadeResumo(UUID id, String nome, UUID planoId, UUID patrocinadorId, Etapa etapa,
            String responsavel, LocalDate proximaAtividade, boolean atrasada, Instant atualizadaEm) {
    }

    record OportunidadeSaida(UUID id, String nome, String email, String telefone, UUID planoId,
            UUID patrocinadorId, Origem origem, Etapa etapa, MotivoPerda motivoPerda, String responsavel,
            UUID pessoaId, Instant criadaEm, long versao, boolean beneficioDefinido,
            List<AtividadeSaida> atividades, List<PropostaSaida> propostas) {
    }

    record AtividadeSaida(UUID id, TipoAtividade tipo, String descricao, LocalDate data, boolean atrasada,
            String criadaPor, Instant concluidaEm, String concluidaPor, String resultado) {
    }

    record PropostaSaida(UUID id, long numero, SituacaoProposta situacao, String cpf, LocalDate dataNascimento,
            String matricula, BigDecimal percentualContribuicao, RegimeTributario regimeTributario,
            String regulamento, LocalDate dataAssinatura, String enviadaPor, String decididaPor,
            Instant decididaEm, String motivo) {
    }

    /** Etapas em aberto, com as oportunidades paradas há mais tempo, e o resultado das encerradas. */
    record FunilSaida(List<ColunaFunil> etapas, long aderiram, long perdidas, Map<MotivoPerda, Long> motivos) {
    }

    record ColunaFunil(Etapa etapa, long total, List<OportunidadeResumo> itens) {
    }

    record AgendaItem(UUID oportunidadeId, String nome, String telefone, String email, String responsavel,
            AtividadeSaida atividade) {
    }
}
