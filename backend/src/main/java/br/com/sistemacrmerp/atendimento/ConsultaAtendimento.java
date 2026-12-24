package br.com.sistemacrmerp.atendimento;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Interface pública do módulo de atendimento, usada pelos demais módulos. Não aplica a restrição por
 * plano e patrocinador nem registra auditoria: quem a usa responde por isso.
 */
public interface ConsultaAtendimento {

    /** Reúne os atendimentos de uma pessoa, com o histórico, para atender a um pedido do titular. */
    List<AtendimentoTitular> porPessoa(UUID pessoaId);

    record AtendimentoTitular(String protocolo, LocalDate recebidoEm, String tipo, String canal, String assunto,
            String plano, String representante, String email, String telefone, String descricao, String situacao,
            String resultado, String resposta, LocalDate dataConclusao, List<AndamentoTitular> andamentos) {
    }

    record AndamentoTitular(Instant momento, String tipo, String descricao) {
    }
}
