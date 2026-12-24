package br.com.sistemacrmerp.pessoas.interno;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import br.com.sistemacrmerp.comum.CpfValido;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Formatos de entrada e saída da API de participantes. O CPF, a agência e a conta
 * nunca são devolvidos por completo.
 */
final class PessoasDados {

    private PessoasDados() {
    }

    /** O texto pesquisado vai no corpo da requisição, e não no endereço, para o CPF não aparecer em logs de acesso. */
    record PesquisaEntrada(@Size(max = 200) String texto, UUID planoId, @Min(0) Integer pagina) {
    }

    record ParticipanteResumo(UUID id, String cpf, String nome, int quantidadeInscricoes) {
    }

    record ParticipanteEntrada(
            @NotBlank @CpfValido String cpf,
            @NotBlank @Size(max = 200) String nome,
            @NotNull @Past LocalDate dataNascimento,
            @Email @Size(max = 254) String email,
            @Size(max = 20) String telefone) {
    }

    /** O CPF identifica a pessoa e não é alterado depois do cadastro. */
    record ParticipanteAlteracao(
            @NotBlank @Size(max = 200) String nome,
            @NotNull @Past LocalDate dataNascimento,
            @Email @Size(max = 254) String email,
            @Size(max = 20) String telefone,
            Long versao) {
    }

    /** Os dados bancários são nulos quando não cadastrados ou quando o perfil não pode vê-los. */
    record ParticipanteSaida(UUID id, String cpf, String nome, LocalDate dataNascimento, String email,
            String telefone, DadosBancariosSaida dadosBancarios, long versao, List<InscricaoSaida> inscricoes) {
    }

    record DadosBancariosEntrada(
            @NotBlank @Pattern(regexp = "[0-9]{3}", message = "informe os três dígitos do banco") String banco,
            @NotBlank @Pattern(regexp = "[0-9]{1,5}(-?[0-9Xx])?", message = "agência inválida") String agencia,
            @NotBlank @Pattern(regexp = "[0-9]{1,15}-?[0-9Xx]", message = "conta inválida; inclua o dígito")
            String conta,
            Long versao) {
    }

    record DadosBancariosSaida(String banco, String agencia, String conta) {
    }

    record InscricaoEntrada(
            @NotNull UUID planoId,
            @NotNull UUID patrocinadorId,
            @NotBlank @Size(max = 30) String matricula,
            @NotNull SituacaoInscricao situacao,
            @NotNull LocalDate dataInscricao) {
    }

    record InscricaoSaida(UUID id, UUID planoId, UUID patrocinadorId, String matricula,
            SituacaoInscricao situacao, LocalDate dataInscricao) {
    }
}
