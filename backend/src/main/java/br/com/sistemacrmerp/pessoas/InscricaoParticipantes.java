package br.com.sistemacrmerp.pessoas;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Interface pública para inscrever em um plano quem teve a proposta de adesão aprovada. Não aplica a
 * restrição por plano e patrocinador: quem a usa responde por isso.
 */
public interface InscricaoParticipantes {

    /** Verifica se já há inscrição, em qualquer situação, no plano e patrocinador. */
    boolean inscrito(String cpf, UUID planoId, UUID patrocinadorId);

    /**
     * Inscreve a pessoa como participante ativo e a cadastra, se o CPF ainda não existir. Em um
     * cadastro existente, só completa o e-mail e o telefone que estiverem vazios.
     *
     * @return identificador da pessoa
     * @throws br.com.sistemacrmerp.comum.RegraNegocioExcecao se o plano não aceitar a inscrição ou se a
     *         data de nascimento divergir da cadastrada
     * @throws br.com.sistemacrmerp.comum.ConflitoExcecao se a pessoa já estiver inscrita ou a matrícula, em uso
     */
    UUID inscrever(NovoParticipante dados);

    record NovoParticipante(String cpf, String nome, LocalDate dataNascimento, String email, String telefone,
            UUID planoId, UUID patrocinadorId, String matricula, LocalDate dataInscricao) {
    }
}
