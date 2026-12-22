package br.com.sistemacrmerp.comum;

import java.util.List;

/**
 * Página de resultados devolvida pela API.
 *
 * @param itens   registros da página
 * @param numero  número da página, a partir de zero
 * @param tamanho quantidade máxima de registros por página
 * @param total   quantidade total de registros encontrados
 */
public record Pagina<T>(List<T> itens, int numero, int tamanho, long total) {
}
