package br.com.sistemacrmerp.comum;

/**
 * Indica conflito com o que já está gravado: registro duplicado ou alterado por outra pessoa.
 */
public class ConflitoExcecao extends RuntimeException {

    public ConflitoExcecao(String mensagem) {
        super(mensagem);
    }

    /**
     * Impede que uma alteração feita sobre dados desatualizados apague a alteração de outra pessoa.
     */
    public static void verificarVersao(long versaoGravada, Long versaoInformada) {
        if (versaoInformada == null || versaoGravada != versaoInformada) {
            throw new ConflitoExcecao(
                    "O registro foi alterado por outra pessoa. Recarregue a página e tente novamente.");
        }
    }
}
