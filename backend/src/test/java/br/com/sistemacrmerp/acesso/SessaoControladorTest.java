package br.com.sistemacrmerp.acesso;

import java.util.List;
import java.util.Map;

import br.com.sistemacrmerp.auditoria.TrilhaAuditoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

@WebMvcTest(SessaoControlador.class)
@Import({ConfiguracaoSeguranca.class, TratadorAcessoNegado.class})
class SessaoControladorTest {

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private JwtDecoder decodificador;

    @MockitoBean
    private TrilhaAuditoria trilha;

    @MockitoBean
    private ControleAcesso acesso;

    @BeforeEach
    void definirAcessoTotal() {
        when(acesso.escopoAtual()).thenReturn(Escopo.TOTAL);
    }

    @Test
    void devolveUsuarioEPerfisDoToken() {
        var requisicao = mvc.get().uri("/api/sessao")
                .with(jwt()
                        .jwt(token -> token
                                .claim("preferred_username", "ana.souza")
                                .claim("name", "Ana Souza")
                                .claim("realm_access", Map.of("roles", List.of("gestor", "atendente"))))
                        .authorities(new ConversorPerfisKeycloak()));

        assertThat(requisicao).hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                        {"login": "ana.souza", "nome": "Ana Souza", "perfis": ["atendente", "gestor"]}
                        """);
    }

    @Test
    void recusaRequisicaoSemToken() {
        assertThat(mvc.get().uri("/api/sessao")).hasStatus(401);
    }

    @Test
    void ignoraTokenSemPerfis() {
        var requisicao = mvc.get().uri("/api/sessao")
                .with(jwt().jwt(token -> token.claim("preferred_username", "joao"))
                        .authorities(new ConversorPerfisKeycloak()));

        assertThat(requisicao).hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                        {"login": "joao", "perfis": []}
                        """);
    }
}
