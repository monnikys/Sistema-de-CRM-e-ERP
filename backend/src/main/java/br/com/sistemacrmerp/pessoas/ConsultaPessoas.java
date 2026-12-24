package br.com.sistemacrmerp.pessoas;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Interface pública do módulo de pessoas, usada pelos demais módulos. Não aplica a restrição por
 * plano e patrocinador nem registra auditoria: quem a usa responde por isso.
 */
public interface ConsultaPessoas {

    /**
     * Reúne todos os dados de uma pessoa, sem mascaramento, para atender a um pedido do titular.
     *
     * @throws br.com.sistemacrmerp.comum.NaoEncontradoExcecao se a pessoa não existir
     */
    DadosTitular buscarTitular(UUID id);

    /** Nomes das pessoas informadas; identificadores desconhecidos são ignorados. */
    Map<UUID, String> nomes(Set<UUID> ids);

    /** Nome da pessoa e planos em que ela tem inscrição, em qualquer situação. */
    Optional<PessoaInscrita> inscricoes(UUID id);

    /** Quem pode ser cobrado em um plano: todas as inscrições, exceto as de desligados. */
    List<InscritoNoPlano> inscritos(UUID planoId);

    record InscritoNoPlano(UUID pessoaId, String nome, UUID patrocinadorId) {
    }

    record PessoaInscrita(UUID id, String nome, List<PlanoInscrito> inscricoes) {
    }

    record PlanoInscrito(UUID planoId, UUID patrocinadorId, boolean desligado) {
    }

    record DadosTitular(UUID id, String cpf, String nome, LocalDate dataNascimento, String email, String telefone,
            ContaBancaria contaBancaria, List<InscricaoTitular> inscricoes) {
    }

    record ContaBancaria(String banco, String agencia, String conta) {
    }

    record InscricaoTitular(String plano, String patrocinador, String matricula, String situacao,
            LocalDate dataInscricao) {
    }
}
