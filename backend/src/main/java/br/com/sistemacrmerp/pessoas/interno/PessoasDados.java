package br.com.sistemacrmerp.pessoas.interno;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

/**
 * Formatos de entrada e saída da API de participantes. O CPF completo nunca é devolvido.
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

    record ParticipanteSaida(UUID id, String cpf, String nome, LocalDate dataNascimento, String email,
            String telefone, long versao, List<InscricaoSaida> inscricoes) {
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
