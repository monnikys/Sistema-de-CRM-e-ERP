package br.com.sistemacrmerp.pessoas.interno;

import br.com.sistemacrmerp.comum.Cifrador;
import jakarta.persistence.AttributeConverter;
import org.springframework.stereotype.Component;

/**
 * Cifra e decifra as colunas sensíveis ao gravar e ler. Cada coluna tem sua identificação, para
 * que o texto cifrado de uma não seja aceito em outra.
 */
abstract class ColunasCifradas implements AttributeConverter<String, String> {

    static final String CPF = "pessoa.cpf";

    private final Cifrador cifrador;
    private final String campo;

    private ColunasCifradas(Cifrador cifrador, String campo) {
        this.cifrador = cifrador;
        this.campo = campo;
    }

    @Override
    public String convertToDatabaseColumn(String valor) {
        return valor == null ? null : cifrador.cifrar(campo, valor);
    }

    @Override
    public String convertToEntityAttribute(String cifrado) {
        return cifrado == null ? null : cifrador.decifrar(campo, cifrado);
    }

    @Component
    static class ColunaCpf extends ColunasCifradas {
        ColunaCpf(Cifrador cifrador) {
            super(cifrador, CPF);
        }
    }

    @Component
    static class ColunaAgencia extends ColunasCifradas {
        ColunaAgencia(Cifrador cifrador) {
            super(cifrador, "pessoa.agencia");
        }
    }

    @Component
    static class ColunaConta extends ColunasCifradas {
        ColunaConta(Cifrador cifrador) {
            super(cifrador, "pessoa.conta");
        }
    }
}
