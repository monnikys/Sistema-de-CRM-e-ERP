package br.com.sistemacrmerp.pessoas.interno;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class CpfTest {

    @ParameterizedTest
    @ValueSource(strings = {"529.982.247-25", "52998224725"})
    void aceitaValidos(String cpf) {
        assertThat(Cpf.valido(cpf)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "529.982.247-26", "11111111111", "5299822472", "abc"})
    void recusaInvalidos(String cpf) {
        assertThat(Cpf.valido(cpf)).isFalse();
    }

    @Test
    void mascaraInicioEFim() {
        assertThat(Cpf.mascarar("52998224725")).isEqualTo("***.982.247-**");
    }
}
