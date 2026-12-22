package br.com.sistemacrmerp.pessoas;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

/**
 * Interface pública para gravar participantes vindos do sistema atual do fundo. Não aplica a
 * restrição por plano e patrocinador: quem a usa deve exigir acesso total.
 */
public interface ImportacaoParticipantes {

    /**
     * Inclui ou atualiza a pessoa, pelo CPF, e a inscrição, pelo plano e patrocinador. E-mail e
     * telefone vazios mantêm o que já está cadastrado.
     *
     * @param origem identificação da carga, gravada na trilha de auditoria
     * @throws br.com.sistemacrmerp.comum.RegraNegocioExcecao se os dados não forem aceitos
     * @throws br.com.sistemacrmerp.comum.ConflitoExcecao se a matrícula já estiver em uso
     */
    Resultado importar(ParticipanteImportado dados, Map<String, ?> origem);

    enum Resultado {
        INCLUIDA, ATUALIZADA, SEM_ALTERACAO
    }

    record ParticipanteImportado(String cpf, String nome, LocalDate dataNascimento, String email, String telefone,
            UUID planoId, UUID patrocinadorId, String matricula, String situacao, LocalDate dataInscricao) {
    }
}
