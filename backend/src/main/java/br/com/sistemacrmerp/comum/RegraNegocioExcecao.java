package br.com.sistemacrmerp.comum;

/**
 * Indica que os dados são bem formados, mas violam uma regra de negócio.
 *
 * <p>A mensagem é exibida ao usuário; por isso, nunca deve conter dados pessoais.
 */
public class RegraNegocioExcecao extends RuntimeException {

    public RegraNegocioExcecao(String mensagem) {
        super(mensagem);
    }
}
