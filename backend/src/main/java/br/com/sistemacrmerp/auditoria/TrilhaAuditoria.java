package br.com.sistemacrmerp.auditoria;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/**
 * Interface pública da trilha de auditoria. O usuário e a origem são obtidos da requisição atual.
 *
 * <p>Os detalhes nunca devem conter valores de dados pessoais: informe os nomes dos campos.
 */
public interface TrilhaAuditoria {

    /**
     * Registra uma operação na mesma transação em que ela ocorre: se o registro falhar, a operação
     * também falha, e uma operação desfeita não deixa registro.
     *
     * @param titulares pessoas cujos dados foram consultados ou alterados
     */
    void registrar(Acao acao, String recurso, UUID recursoId, Collection<UUID> titulares, Map<String, ?> detalhes);

    /**
     * Registra uma tentativa de acesso recusada, em transação própria, pois a operação será desfeita.
     */
    void registrarNegativa(String recurso, UUID recursoId, Map<String, ?> detalhes);
}
