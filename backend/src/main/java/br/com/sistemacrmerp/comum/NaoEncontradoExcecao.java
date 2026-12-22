package br.com.sistemacrmerp.comum;

/**
 * Indica que o registro solicitado não existe.
 */
public class NaoEncontradoExcecao extends RuntimeException {

    public NaoEncontradoExcecao(String mensagem) {
        super(mensagem);
    }
}
