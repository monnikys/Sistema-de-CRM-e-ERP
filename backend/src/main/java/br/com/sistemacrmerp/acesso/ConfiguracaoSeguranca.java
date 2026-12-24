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

    /** Quem consulta a estrutura do fundo, que não contém dados pessoais. */
    private static final String[] ESTRUTURA =
            {"administrador", "gestor", "atendente", "auditor", "encarregado", "rh-patrocinador"};
    private static final String[] PARTICIPANTES =
            {"administrador", "gestor", "atendente", "encarregado", "rh-patrocinador"};
    /** Equipe do fundo que trabalha a adesão; o RH do patrocinador não vê quem recusou o plano. */
    private static final String[] ADESAO = {"administrador", "gestor", "atendente"};
    /** Equipe do fundo que atende; o RH do patrocinador não vê pedidos nem reclamações dos empregados. */
    private static final String[] ATENDIMENTO = {"administrador", "gestor", "atendente"};
    /** Equipe do fundo que consulta cobranças; o RH do patrocinador não vê débitos dos participantes. */
    private static final String[] COBRANCA = {"administrador", "gestor", "atendente"};
    private static final String[] ESCRITA = {"administrador", "gestor"};

    @Bean
    SecurityFilterChain cadeiaDeSeguranca(HttpSecurity http, TratadorAcessoNegado tratadorAcessoNegado)
            throws Exception {
        http
                .authorizeHttpRequests(regras -> regras
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers("/api/sessao").authenticated()
                        .requestMatchers("/api/auditoria/**").hasAnyRole("administrador", "auditor")
                        .requestMatchers("/api/autorizacoes/**").hasRole("administrador")
                        .requestMatchers("/api/privacidade/**").hasAnyRole("administrador", "encarregado")
                        // A pesquisa usa POST para não expor o CPF no endereço, mas é uma leitura.
                        .requestMatchers(HttpMethod.POST, "/api/participantes/pesquisa").hasAnyRole(PARTICIPANTES)
                        .requestMatchers(HttpMethod.GET, "/api/participantes/**").hasAnyRole(PARTICIPANTES)
                        .requestMatchers(HttpMethod.GET, "/api/entidade", "/api/planos/**", "/api/patrocinadores")
                        .hasAnyRole(ESTRUTURA)
                        .requestMatchers("/api/entidade").hasRole("administrador")
                        .requestMatchers("/api/planos/**", "/api/patrocinadores/**", "/api/participantes/**",
                                "/api/cargas/**").hasAnyRole(ESCRITA)
                        // Quem analisa a proposta precisa poder cadastrar participantes.
                        .requestMatchers("/api/adesao/oportunidades/*/propostas/*/decisao").hasAnyRole(ESCRITA)
                        .requestMatchers("/api/adesao/**").hasAnyRole(ADESAO)
                        .requestMatchers(HttpMethod.GET, "/api/atendimentos/assuntos").hasAnyRole(ATENDIMENTO)
                        .requestMatchers("/api/atendimentos/assuntos/**", "/api/atendimentos/*/prazo")
                        .hasAnyRole(ESCRITA)
                        .requestMatchers("/api/atendimentos/**").hasAnyRole(ATENDIMENTO)
                        .requestMatchers(HttpMethod.GET, "/api/cobrancas/**").hasAnyRole(COBRANCA)
                        .requestMatchers("/api/cobrancas/pesquisa", "/api/cobrancas/*/contatos")
                        .hasAnyRole(COBRANCA)
                        .requestMatchers("/api/cobrancas/**").hasAnyRole(ESCRITA)
                        // Rotas novas ficam fechadas até receberem uma regra própria.
                        .requestMatchers("/api/**").denyAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(servidor -> servidor
                        .accessDeniedHandler(tratadorAcessoNegado)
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
