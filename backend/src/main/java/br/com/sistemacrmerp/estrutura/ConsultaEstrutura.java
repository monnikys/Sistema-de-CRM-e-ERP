package br.com.sistemacrmerp.estrutura;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Interface pública do módulo de estrutura, usada pelos demais módulos.
 */
public interface ConsultaEstrutura {

    /**
     * Verifica se o plano aceita a inscrição de um participante pelo patrocinador na data informada.
     *
     * @throws br.com.sistemacrmerp.comum.RegraNegocioExcecao se a inscrição não for permitida
     */
    void verificarInscricaoPermitida(UUID planoId, UUID patrocinadorId, LocalDate dataInscricao);

    String nomePlano(UUID id);

    String nomePatrocinador(UUID id);

    /** Localiza o plano pelo CNPB, com ou sem pontuação. */
    Optional<UUID> planoPorCnpb(String cnpb);

    /** Localiza o patrocinador ou instituidor pelo CNPJ, com ou sem pontuação. */
    Optional<UUID> patrocinadorPorCnpj(String cnpj);
}
