package br.com.sistemacrmerp.estrutura.interno;

import java.util.Locale;

/**
 * Regras do CNPJ, inclusive no formato alfanumérico: doze posições com letras ou números e
 * dois dígitos verificadores numéricos.
 */
final class Cnpj {

    private Cnpj() {
    }

    /** Remove a pontuação e padroniza as letras em maiúsculas. */
    static String normalizar(String valor) {
        return valor.replaceAll("[.\\-/\\s]", "").toUpperCase(Locale.ROOT);
    }

    static boolean valido(String valor) {
        String cnpj = normalizar(valor);
        if (!cnpj.matches("[0-9A-Z]{12}[0-9]{2}") || cnpj.chars().distinct().count() == 1) {
            return false;
        }
        return digito(cnpj, 12) == cnpj.charAt(12) - '0' && digito(cnpj, 13) == cnpj.charAt(13) - '0';
    }

    /** Módulo 11 com pesos de 2 a 9, da direita para a esquerda; cada letra vale seu código ASCII menos 48. */
    private static int digito(String cnpj, int posicoes) {
        int soma = 0;
        for (int i = 0; i < posicoes; i++) {
            int peso = 2 + (posicoes - 1 - i) % 8;
            soma += (cnpj.charAt(i) - '0') * peso;
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
