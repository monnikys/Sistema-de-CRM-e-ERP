package br.com.sistemacrmerp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Sobe a aplicação completa com um PostgreSQL real em contêiner e confere a
 * verificação de saúde e a proteção da API.
 */
class AplicacaoIntegracaoTest extends TesteIntegracao {

    @Test
    void verificacaoDeSaudeEhPublica() {
        assertThat(mvc.get().uri("/actuator/health")).hasStatusOk();
    }

    @Test
    void apiExigeAutenticacao() {
        assertThat(mvc.get().uri("/api/sessao")).hasStatus(401);
    }
}
