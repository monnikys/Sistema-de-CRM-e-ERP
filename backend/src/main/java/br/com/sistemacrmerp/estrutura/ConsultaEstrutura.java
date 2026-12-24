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

    /** Verifica se há convênio de adesão, atual ou encerrado, entre o plano e o patrocinador. */
    boolean vinculados(UUID planoId, UUID patrocinadorId);

    /** Indica se o plano é de benefício definido (BD), sem saldo de conta individual. */
    boolean beneficioDefinido(UUID planoId);

    /** Identificação do regulamento em vigor no plano na data informada. */
    Optional<String> regulamentoVigente(UUID planoId, LocalDate data);

    String nomePatrocinador(UUID id);

    /** Localiza o plano pelo CNPB, com ou sem pontuação. */
    Optional<UUID> planoPorCnpb(String cnpb);

    /** Localiza o patrocinador ou instituidor pelo CNPJ, com ou sem pontuação. */
    Optional<UUID> patrocinadorPorCnpj(String cnpj);
}
