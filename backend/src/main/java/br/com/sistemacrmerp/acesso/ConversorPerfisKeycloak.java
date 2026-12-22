package br.com.sistemacrmerp.acesso;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Converte os perfis do realm do Keycloak, presentes em {@code realm_access.roles},
 * em autoridades do Spring Security com o prefixo {@code ROLE_}.
 */
class ConversorPerfisKeycloak implements Converter<Jwt, Collection<GrantedAuthority>> {

    static final String PREFIXO_PERFIL = "ROLE_";

    @Override
    public Collection<GrantedAuthority> convert(Jwt token) {
        Map<String, Object> acessoRealm = token.getClaimAsMap("realm_access");
        if (acessoRealm == null || !(acessoRealm.get("roles") instanceof Collection<?> perfis)) {
            return List.of();
        }
        return perfis.stream()
                .map(String::valueOf)
                .map(perfil -> (GrantedAuthority) new SimpleGrantedAuthority(PREFIXO_PERFIL + perfil))
                .toList();
    }
}
