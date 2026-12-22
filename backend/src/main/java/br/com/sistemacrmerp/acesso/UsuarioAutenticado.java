package br.com.sistemacrmerp.acesso;

import java.util.List;

/**
 * Dados do usuário autenticado devolvidos ao frontend.
 *
 * @param login  nome de usuário no Keycloak
 * @param nome   nome completo para exibição
 * @param perfis perfis atribuídos ao usuário, sem o prefixo técnico
 * @param acessoRestrito verdadeiro quando o usuário só vê alguns planos ou patrocinadores
 */
public record UsuarioAutenticado(String login, String nome, List<String> perfis, boolean acessoRestrito) {
}
