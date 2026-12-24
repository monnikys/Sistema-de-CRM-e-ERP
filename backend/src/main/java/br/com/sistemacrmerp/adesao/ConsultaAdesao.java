package br.com.sistemacrmerp.adesao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Interface pública do módulo de adesão, usada pelos demais módulos. Não aplica a restrição por plano
 * e patrocinador nem registra auditoria: quem a usa responde por isso.
 */
public interface ConsultaAdesao {

    /** Reúne o que há sobre uma pessoa no CRM de adesão, para atender a um pedido do titular. */
    List<AdesaoTitular> porCpf(String cpf);

    record AdesaoTitular(String plano, String patrocinador, String nome, String email, String telefone,
            String origem, String etapa, String motivoPerda, List<ContatoTitular> contatos,
            List<PropostaTitular> propostas) {
    }

    record ContatoTitular(LocalDate data, String tipo, String descricao, String resultado) {
    }

    record PropostaTitular(long numero, String situacao, LocalDate dataNascimento, String matricula,
            BigDecimal percentualContribuicao, String regimeTributario, LocalDate dataAssinatura, String motivo) {
    }
}
