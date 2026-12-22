package br.com.sistemacrmerp.estrutura.interno;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class CnpjTest {

    @ParameterizedTest
    @ValueSource(strings = {"11.222.333/0001-81", "11222333000181", "12.ABC.345/01DE-35", "12abc34501de35"})
    void aceitaNumericoEAlfanumerico(String cnpj) {
        assertThat(Cnpj.valido(cnpj)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "11.222.333/0001-82", "12.ABC.345/01DE-36", "00000000000000", "1122233300018", "12ABC34501DEAB"})
    void recusaInvalidos(String cnpj) {
        assertThat(Cnpj.valido(cnpj)).isFalse();
    }
}
