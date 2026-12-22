package br.com.sistemacrmerp;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Garante que os módulos respeitam as fronteiras definidas no guia de contribuição:
 * nenhum módulo acessa partes internas de outro, e não há dependências circulares.
 */
class ModularidadeTest {

    private final ApplicationModules modulos = ApplicationModules.of(Aplicacao.class);

    @Test
    void modulosRespeitamAsFronteiras() {
        modulos.verify();
    }
}
