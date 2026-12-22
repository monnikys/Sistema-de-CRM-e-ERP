package br.com.sistemacrmerp.acesso;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Configuração de segurança da API.
 *
 * <p>A API não guarda sessão: toda requisição traz um token emitido pelo Keycloak do
 * fundo, validado pela assinatura e pelo emissor. Apenas a verificação de saúde é pública.
 */
@Configuration
class ConfiguracaoSeguranca {

    private static final String[] LEITURA = {"administrador", "gestor", "atendente"};
    private static final String[] ESCRITA = {"administrador", "gestor"};

    @Bean
    SecurityFilterChain cadeiaDeSeguranca(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(regras -> regras
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers("/api/sessao").authenticated()
                        .requestMatchers("/api/auditoria/**").hasAnyRole("administrador", "auditor")
                        // A pesquisa usa POST para não expor o CPF no endereço, mas é uma leitura.
                        .requestMatchers(HttpMethod.POST, "/api/participantes/pesquisa").hasAnyRole(LEITURA)
                        .requestMatchers(HttpMethod.GET, "/api/**").hasAnyRole(LEITURA)
                        .requestMatchers("/api/entidade").hasRole("administrador")
                        .requestMatchers("/api/**").hasAnyRole(ESCRITA)
                        .anyRequest().authenticated())
                .oauth2ResourceServer(servidor -> servidor
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(conversorAutenticacao())))
                .sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Sem sessão nem cookies de autenticação, a proteção CSRF não se aplica.
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults());
        return http.build();
    }

    @Bean
    CorsConfigurationSource origensPermitidas(
            @Value("${aplicacao.cors.origens-permitidas}") List<String> origens) {
        CorsConfiguration configuracao = new CorsConfiguration();
        configuracao.setAllowedOrigins(origens);
        configuracao.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuracao.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        UrlBasedCorsConfigurationSource fonte = new UrlBasedCorsConfigurationSource();
        fonte.registerCorsConfiguration("/api/**", configuracao);
        return fonte;
    }

    private JwtAuthenticationConverter conversorAutenticacao() {
        JwtAuthenticationConverter conversor = new JwtAuthenticationConverter();
        conversor.setJwtGrantedAuthoritiesConverter(new ConversorPerfisKeycloak());
        conversor.setPrincipalClaimName("preferred_username");
        return conversor;
    }
}
