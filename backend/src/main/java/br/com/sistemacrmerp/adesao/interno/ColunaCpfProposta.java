package br.com.sistemacrmerp.adesao.interno;

import br.com.sistemacrmerp.comum.Cifrador;
import jakarta.persistence.AttributeConverter;
import org.springframework.stereotype.Component;

/**
 * Cifra e decifra o CPF da proposta ao gravar e ler.
 */
@Component
class ColunaCpfProposta implements AttributeConverter<String, String> {

    static final String CAMPO = "proposta_adesao.cpf";

    private final Cifrador cifrador;

    ColunaCpfProposta(Cifrador cifrador) {
        this.cifrador = cifrador;
    }

    @Override
    public String convertToDatabaseColumn(String valor) {
        return valor == null ? null : cifrador.cifrar(CAMPO, valor);
    }

    @Override
    public String convertToEntityAttribute(String cifrado) {
        return cifrado == null ? null : cifrador.decifrar(CAMPO, cifrado);
    }
}
