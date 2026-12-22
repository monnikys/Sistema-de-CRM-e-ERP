package br.com.sistemacrmerp.acesso;

import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Informa ao frontend quem é o usuário autenticado e quais perfis ele possui.
 */
@RestController
@RequestMapping("/api/sessao")
class SessaoControlador {

    private final ControleAcesso acesso;

    SessaoControlador(ControleAcesso acesso) {
        this.acesso = acesso;
    }

    @GetMapping
    UsuarioAutenticado usuarioAtual(JwtAuthenticationToken autenticacao) {
        List<String> perfis = autenticacao.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(autoridade -> autoridade.startsWith(ConversorPerfisKeycloak.PREFIXO_PERFIL))
                .map(autoridade -> autoridade.substring(ConversorPerfisKeycloak.PREFIXO_PERFIL.length()))
                .sorted()
                .toList();
        String login = autenticacao.getToken().getClaimAsString("preferred_username");
        String nome = autenticacao.getToken().getClaimAsString("name");
        return new UsuarioAutenticado(login, nome, perfis, !acesso.escopoAtual().irrestrito());
    }
}
