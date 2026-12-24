package br.com.sistemacrmerp.comum;

/**
 * Regras do CPF: normalização, dígitos verificadores e mascaramento.
 */
public final class Cpf {

    private Cpf() {
    }

    /** Remove a pontuação. */
    public static String normalizar(String valor) {
        return valor.replaceAll("[.\\-\\s]", "");
    }

    public static boolean valido(String valor) {
        String cpf = normalizar(valor);
        if (!cpf.matches("[0-9]{11}") || cpf.chars().distinct().count() == 1) {
            return false;
        }
        return digito(cpf, 9) == cpf.charAt(9) - '0' && digito(cpf, 10) == cpf.charAt(10) - '0';
    }

    /** Exibe apenas os seis dígitos centrais, o suficiente para conferência no atendimento. */
    public static String mascarar(String cpf) {
        return "***." + cpf.substring(3, 6) + "." + cpf.substring(6, 9) + "-**";
    }

    public static String formatar(String cpf) {
        return cpf.replaceFirst("(.{3})(.{3})(.{3})(.{2})", "$1.$2.$3-$4");
    }

    private static int digito(String cpf, int posicoes) {
        int soma = 0;
        for (int i = 0; i < posicoes; i++) {
            soma += (cpf.charAt(i) - '0') * (posicoes + 1 - i);
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
