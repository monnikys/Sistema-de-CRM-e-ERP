package br.com.sistemacrmerp.auditoria;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Compara dois estados de um registro para compor os detalhes da auditoria.
 */
public final class Diferencas {

    private static final JsonMapper CONVERSOR = JsonMapper.builder().build();
    private static final TypeReference<TreeMap<String, Object>> MAPA = new TypeReference<>() {
    };

    private Diferencas() {
    }

    /** Valores anteriores e novos de cada campo alterado. Use apenas em cadastros sem dados pessoais. */
    public static Map<String, Object> valores(Object antes, Object depois) {
        Map<String, Object> anterior = mapa(antes);
        Map<String, Object> novo = mapa(depois);
        Map<String, Object> alterados = new TreeMap<>();
        novo.forEach((campo, valor) -> {
            if (!campo.equals("versao") && !Objects.equals(valor, anterior.get(campo))) {
                Map<String, Object> mudanca = new TreeMap<>();
                mudanca.put("antes", anterior.get(campo));
                mudanca.put("depois", valor);
                alterados.put(campo, mudanca);
            }
        });
        return alterados;
    }

    /** Somente os nomes dos campos alterados, para cadastros com dados pessoais. */
    public static List<String> campos(Object antes, Object depois) {
        return List.copyOf(valores(antes, depois).keySet());
    }

    private static Map<String, Object> mapa(Object valor) {
        return valor == null ? Map.of() : CONVERSOR.convertValue(valor, MAPA);
    }
}
