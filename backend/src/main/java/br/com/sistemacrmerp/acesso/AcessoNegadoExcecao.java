package br.com.sistemacrmerp.acesso;

import org.springframework.security.access.AccessDeniedException;

/**
 * Operação recusada pela restrição de acesso do usuário.
 */
public class AcessoNegadoExcecao extends AccessDeniedException {

    public AcessoNegadoExcecao(String mensagem) {
        super(mensagem);
    }
}
