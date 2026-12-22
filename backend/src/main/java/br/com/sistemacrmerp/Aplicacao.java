package br.com.sistemacrmerp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Ponto de entrada do backend.
 *
 * <p>O backend é um monólito modular: cada pacote direto deste pacote é um módulo
 * independente, com fronteiras verificadas pelo teste de modularidade.
 */
@SpringBootApplication
public class Aplicacao {

    public static void main(String[] args) {
        SpringApplication.run(Aplicacao.class, args);
    }
}
