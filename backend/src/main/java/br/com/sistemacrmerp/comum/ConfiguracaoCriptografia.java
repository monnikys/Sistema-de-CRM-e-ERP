package br.com.sistemacrmerp.comum;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Cria o {@link Cifrador} com as chaves do ambiente. Sem chaves, a aplicação não inicia.
 */
@Configuration
@EnableConfigurationProperties(Cifrador.class)
class ConfiguracaoCriptografia {
}
