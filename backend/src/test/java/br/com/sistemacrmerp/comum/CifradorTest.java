package br.com.sistemacrmerp.comum;

import java.util.Base64;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class CifradorTest {

    private static final String CHAVE_1 = chave(1);
    private static final String CHAVE_2 = chave(2);
    private static final String INDICE = chave(3);

    private final Cifrador cifrador = new Cifrador(Map.of("k1", CHAVE_1), "k1", INDICE);

    @Test
    void cifraDeFormaDiferenteACadaVezERecuperaOValor() {
        String primeiro = cifrador.cifrar("campo", "52998224725");
        String segundo = cifrador.cifrar("campo", "52998224725");

        assertThat(primeiro).startsWith("k1:").isNotEqualTo(segundo);
        assertThat(cifrador.decifrar("campo", primeiro)).isEqualTo("52998224725");
    }

    @Test
    void recusaTextoAdulteradoOuDeOutroCampo() {
        String cifrado = cifrador.cifrar("campo", "valor");
        byte[] conteudo = Base64.getDecoder().decode(cifrado.substring(3));
        conteudo[conteudo.length - 1] ^= 1;

        assertThatIllegalStateException()
                .isThrownBy(() -> cifrador.decifrar("campo", "k1:" + Base64.getEncoder().encodeToString(conteudo)));
        assertThatIllegalStateException().isThrownBy(() -> cifrador.decifrar("outro", cifrado));
    }

    @Test
    void depoisDaTrocaDeChaveAindaLeOsDadosAntigos() {
        String antigo = cifrador.cifrar("campo", "valor");
        Cifrador novo = new Cifrador(Map.of("k1", CHAVE_1, "k2", CHAVE_2), "k2", INDICE);

        assertThat(novo.decifrar("campo", antigo)).isEqualTo("valor");
        assertThat(novo.cifrar("campo", "valor")).startsWith("k2:");
        assertThat(novo.indice("campo", "valor")).isEqualTo(cifrador.indice("campo", "valor"));
    }

    @Test
    void naoAceitaConfiguracaoSemChaveOuComChaveFraca() {
        assertThatIllegalStateException().isThrownBy(() -> new Cifrador(null, null, null));
        assertThatIllegalStateException().isThrownBy(() -> new Cifrador(Map.of("k1", "AAAA"), "k1", INDICE));
        assertThatIllegalStateException().isThrownBy(() -> new Cifrador(Map.of("k1", CHAVE_1), "k1", CHAVE_1));
    }

    private static String chave(int valor) {
        byte[] conteudo = new byte[32];
        conteudo[0] = (byte) valor;
        return Base64.getEncoder().encodeToString(conteudo);
    }
}
