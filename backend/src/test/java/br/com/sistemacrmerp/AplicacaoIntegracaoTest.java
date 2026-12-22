package br.com.sistemacrmerp;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Sobe a aplicação completa com um PostgreSQL real em contêiner e confere a
 * verificação de saúde e a proteção da API.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class AplicacaoIntegracaoTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer banco = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired
    private MockMvcTester mvc;

    @Test
    void verificacaoDeSaudeEhPublica() {
        assertThat(mvc.get().uri("/actuator/health")).hasStatusOk();
    }

    @Test
    void apiExigeAutenticacao() {
        assertThat(mvc.get().uri("/api/sessao")).hasStatus(401);
    }
}
