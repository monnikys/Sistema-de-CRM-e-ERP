package br.com.sistemacrmerp.integracao.interno;

import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import br.com.sistemacrmerp.comum.RegraNegocioExcecao;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

/**
 * Lê o arquivo de participantes: CSV separado por ponto e vírgula, com cabeçalho e colunas em
 * qualquer ordem, em UTF-8 ou Windows-1252.
 */
final class LeitorArquivo {

    static final List<String> OBRIGATORIAS = List.of("cpf", "nome", "data_nascimento", "cnpb", "cnpj_patrocinador",
            "matricula", "situacao", "data_inscricao");

    private static final CSVFormat FORMATO = CSVFormat.DEFAULT.builder().setDelimiter(';').setTrim(true)
            .setIgnoreEmptyLines(true).get();

    private LeitorArquivo() {
    }

    /**
     * @param numero número da linha no arquivo, como aparece em um editor ou planilha
     * @param campos valores por nome de coluna
     */
    record Linha(int numero, Map<String, String> campos) {
    }

    static List<Linha> ler(byte[] conteudo) {
        try (CSVParser leitor = FORMATO.parse(new StringReader(texto(conteudo)))) {
            List<Linha> linhas = new ArrayList<>();
            List<String> colunas = null;
            long inicio = 1;
            for (CSVRecord registro : leitor) {
                if (colunas == null) {
                    colunas = cabecalho(registro);
                } else {
                    linhas.add(new Linha((int) inicio, campos(colunas, registro)));
                }
                inicio = leitor.getCurrentLineNumber() + 1;
            }
            if (linhas.isEmpty()) {
                throw new RegraNegocioExcecao("O arquivo não tem nenhuma linha de participante.");
            }
            return linhas;
        } catch (IOException | UncheckedIOException | IllegalStateException excecao) {
            throw new RegraNegocioExcecao("O arquivo não é um CSV válido, separado por ponto e vírgula.");
        }
    }

    private static List<String> cabecalho(CSVRecord registro) {
        List<String> colunas = registro.stream().map(nome -> nome.toLowerCase(Locale.ROOT)).toList();
        List<String> ausentes = OBRIGATORIAS.stream().filter(nome -> !colunas.contains(nome)).toList();
        if (!ausentes.isEmpty()) {
            throw new RegraNegocioExcecao("Faltam colunas no cabeçalho do arquivo: " + String.join(", ", ausentes)
                    + ".");
        }
        return colunas;
    }

    private static Map<String, String> campos(List<String> colunas, CSVRecord registro) {
        Map<String, String> campos = new LinkedHashMap<>();
        for (int i = 0; i < colunas.size() && i < registro.size(); i++) {
            campos.put(colunas.get(i), registro.get(i));
        }
        return campos;
    }

    private static String texto(byte[] conteudo) {
        String texto;
        try {
            texto = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(conteudo)).toString();
        } catch (CharacterCodingException excecao) {
            texto = new String(conteudo, Charset.forName("windows-1252"));
        }
        // Marca de ordem de bytes gravada por algumas planilhas.
        return texto.startsWith("\uFEFF") ? texto.substring(1) : texto;
    }
}
