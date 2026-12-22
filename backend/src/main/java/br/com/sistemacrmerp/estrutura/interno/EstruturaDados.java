package br.com.sistemacrmerp.estrutura.interno;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Formatos de entrada e saída da API de estrutura.
 *
 * <p>Nas alterações, {@code versao} é a versão lida pelo usuário; se outra pessoa tiver
 * alterado o registro nesse intervalo, a gravação é recusada. Na inclusão, ela é dispensada.
 */
final class EstruturaDados {

    private EstruturaDados() {
    }

    record EntidadeEntrada(
            @NotBlank @CnpjValido String cnpj,
            @NotBlank @Size(max = 200) String razaoSocial,
            @NotBlank @Size(max = 30) String sigla,
            @Size(max = 20) String codigoPrevic,
            Long versao) {
    }

    record EntidadeSaida(String cnpj, String razaoSocial, String sigla, String codigoPrevic, long versao) {
    }

    record PatrocinadorEntrada(
            @NotBlank @CnpjValido String cnpj,
            @NotBlank @Size(max = 200) String razaoSocial,
            @NotNull TipoPatrocinador tipo,
            Long versao) {
    }

    record PatrocinadorSaida(UUID id, String cnpj, String razaoSocial, TipoPatrocinador tipo, long versao) {
    }

    record PlanoEntrada(
            @NotBlank
            @Pattern(regexp = "\\d{4}\\.?\\d{4}-?\\d{2}", message = "use o formato 0000.0000-00")
            String cnpb,
            @NotBlank @Size(max = 200) String nome,
            @NotNull Modalidade modalidade,
            @NotNull SituacaoPlano situacao,
            @NotNull LocalDate dataInicio,
            LocalDate dataFechamento,
            Long versao) {
    }

    record PlanoResumo(UUID id, String cnpb, String nome, Modalidade modalidade, SituacaoPlano situacao) {
    }

    record PlanoSaida(UUID id, String cnpb, String nome, Modalidade modalidade, SituacaoPlano situacao,
            LocalDate dataInicio, LocalDate dataFechamento, long versao,
            List<RegulamentoSaida> regulamentos, List<ConvenioSaida> convenios) {
    }

    record RegulamentoEntrada(
            @NotBlank @Size(max = 200) String identificacao,
            @NotNull LocalDate inicioVigencia) {
    }

    /** O fim da vigência é nulo no regulamento mais recente. */
    record RegulamentoSaida(UUID id, String identificacao, LocalDate inicioVigencia, LocalDate fimVigencia,
            boolean vigente) {
    }

    record ConvenioEntrada(@NotNull UUID patrocinadorId, @NotNull LocalDate dataInicio, LocalDate dataFim) {
    }

    record ConvenioSaida(UUID id, UUID patrocinadorId, String razaoSocial, TipoPatrocinador tipo,
            LocalDate dataInicio, LocalDate dataFim) {
    }
}
