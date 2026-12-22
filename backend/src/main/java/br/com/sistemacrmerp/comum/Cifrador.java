package br.com.sistemacrmerp.comum;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.stream.Collectors;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Criptografia adicional das colunas sensíveis, como CPF e dados bancários.
 *
 * <p>Usa AES-256 em modo GCM: o mesmo valor gera textos cifrados diferentes, e qualquer alteração
 * é detectada na leitura. Como isso impede a busca, o CPF tem também um índice, calculado com
 * HMAC-SHA-256 e uma chave separada, que permite apenas a comparação de valores iguais.
 *
 * <p>O texto cifrado começa com o nome da chave usada. Para trocar a chave, inclua a nova em
 * {@code chaves}, aponte {@code chaveAtual} para ela e mantenha a antiga até regravar os dados.
 */
@ConfigurationProperties("aplicacao.criptografia")
public final class Cifrador {

    private static final int TAMANHO_CHAVE = 32;
    private static final int TAMANHO_VETOR = 12;
    private static final int BITS_AUTENTICACAO = 128;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final Map<String, SecretKey> chaves;
    private final String chaveAtual;
    private final SecretKey chaveIndice;

    /**
     * @param chaves      chaves de 32 bytes em Base64, identificadas por um nome curto
     * @param chaveAtual  nome da chave usada nas gravações
     * @param chaveIndice chave de 32 bytes, em Base64, do índice de busca
     */
    public Cifrador(Map<String, String> chaves, String chaveAtual, String chaveIndice) {
        if (chaves == null || chaveAtual == null || !chaves.containsKey(chaveAtual)) {
            throw new IllegalStateException("Configure as chaves de criptografia da aplicação (veja o LEIAME.md).");
        }
        this.chaves = chaves.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, item -> chave(item.getValue(), "AES")));
        this.chaveAtual = chaveAtual;
        this.chaveIndice = chave(chaveIndice, "HmacSHA256");
        if (chaves.containsValue(chaveIndice)) {
            throw new IllegalStateException("A chave do índice deve ser diferente das chaves de dados.");
        }
    }

    private static SecretKey chave(String base64, String algoritmo) {
        byte[] conteudo = base64 == null ? new byte[0] : Base64.getDecoder().decode(base64.strip());
        if (conteudo.length != TAMANHO_CHAVE) {
            throw new IllegalStateException("Cada chave de criptografia deve ter 32 bytes, em Base64.");
        }
        return new SecretKeySpec(conteudo, algoritmo);
    }

    /**
     * @param campo identificação da coluna; um texto cifrado não pode ser lido como se fosse de outra
     */
    public String cifrar(String campo, String valor) {
        try {
            byte[] vetor = new byte[TAMANHO_VETOR];
            ALEATORIO.nextBytes(vetor);
            Cipher cifra = preparar(Cipher.ENCRYPT_MODE, chaves.get(chaveAtual), vetor, campo);
            byte[] cifrado = cifra.doFinal(valor.getBytes(StandardCharsets.UTF_8));
            byte[] conteudo = ByteBuffer.allocate(vetor.length + cifrado.length).put(vetor).put(cifrado).array();
            return chaveAtual + ":" + Base64.getEncoder().encodeToString(conteudo);
        } catch (GeneralSecurityException falha) {
            throw new IllegalStateException("Falha ao cifrar o campo " + campo, falha);
        }
    }

    public String decifrar(String campo, String cifrado) {
        int separador = cifrado.indexOf(':');
        SecretKey chave = separador < 0 ? null : chaves.get(cifrado.substring(0, separador));
        if (chave == null) {
            throw new IllegalStateException("Chave de criptografia desconhecida no campo " + campo);
        }
        try {
            byte[] conteudo = Base64.getDecoder().decode(cifrado.substring(separador + 1));
            byte[] vetor = new byte[TAMANHO_VETOR];
            ByteBuffer leitura = ByteBuffer.wrap(conteudo).get(vetor);
            byte[] corpo = new byte[leitura.remaining()];
            leitura.get(corpo);
            return new String(preparar(Cipher.DECRYPT_MODE, chave, vetor, campo).doFinal(corpo),
                    StandardCharsets.UTF_8);
        } catch (GeneralSecurityException falha) {
            throw new IllegalStateException("Falha ao decifrar o campo " + campo, falha);
        }
    }

    /** Valor determinístico, sem volta sem a chave, usado para localizar registros e impedir duplicidade. */
    public String indice(String campo, String valor) {
        try {
            Mac resumo = Mac.getInstance("HmacSHA256");
            resumo.init(chaveIndice);
            return HexFormat.of().formatHex(resumo.doFinal((campo + ":" + valor).getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException falha) {
            throw new IllegalStateException("Falha ao calcular o índice do campo " + campo, falha);
        }
    }

    private static Cipher preparar(int modo, SecretKey chave, byte[] vetor, String campo)
            throws GeneralSecurityException {
        Cipher cifra = Cipher.getInstance("AES/GCM/NoPadding");
        cifra.init(modo, chave, new GCMParameterSpec(BITS_AUTENTICACAO, vetor));
        cifra.updateAAD(campo.getBytes(StandardCharsets.UTF_8));
        return cifra;
    }
}
