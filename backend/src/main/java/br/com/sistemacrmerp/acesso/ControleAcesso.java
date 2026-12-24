package br.com.sistemacrmerp.acesso;

import java.util.UUID;

/**
 * Interface pública do módulo de acesso: o que o usuário da requisição atual pode ver e alterar.
 */
public interface ControleAcesso {

    Escopo escopoAtual();

    /** Login do usuário atual, em minúsculas. */
    String loginAtual();

    /** Verifica se o usuário atual tem ao menos um dos perfis. */
    boolean possuiPerfil(String... perfis);

    /**
     * Recusa a operação a quem tem acesso restrito a alguns planos ou patrocinadores.
     *
     * @throws AcessoNegadoExcecao se o acesso do usuário for restrito
     */
    void exigirAcessoTotal(String recurso);

    /**
     * Recusa a operação fora dos planos e patrocinadores do usuário e registra a tentativa.
     *
     * @throws AcessoNegadoExcecao se a combinação não for permitida
     */
    void exigirPermissao(UUID planoId, UUID patrocinadorId, String recurso);
}
