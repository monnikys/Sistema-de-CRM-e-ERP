package br.com.sistemacrmerp.comum;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Relógio da aplicação no fuso de Brasília, para que as vigências mudem à meia-noite local
 * em qualquer nuvem.
 */
@Configuration
class ConfiguracaoRelogio {

    @Bean
    Clock relogio() {
        return Clock.system(ZoneId.of("America/Sao_Paulo"));
    }
}
