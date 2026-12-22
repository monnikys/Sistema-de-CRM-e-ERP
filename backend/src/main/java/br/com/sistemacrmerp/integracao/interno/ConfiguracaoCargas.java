package br.com.sistemacrmerp.integracao.interno;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Fila das cargas: uma por vez, para não disputar o banco com o uso normal do sistema.
 */
@Configuration
class ConfiguracaoCargas {

    @Bean(defaultCandidate = false)
    ThreadPoolTaskExecutor filaDeCargas() {
        ThreadPoolTaskExecutor fila = new ThreadPoolTaskExecutor();
        fila.setCorePoolSize(1);
        fila.setMaxPoolSize(1);
        fila.setThreadNamePrefix("carga-");
        return fila;
    }
}
