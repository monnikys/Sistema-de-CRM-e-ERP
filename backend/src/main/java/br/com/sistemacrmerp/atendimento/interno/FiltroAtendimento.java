package br.com.sistemacrmerp.atendimento.interno;

import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;

import br.com.sistemacrmerp.acesso.Escopo;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

/**
 * Condições das consultas de atendimento. Um filtro nulo ou vazio é ignorado; o escopo do usuário, nunca.
 */
final class FiltroAtendimento {

    private FiltroAtendimento() {
    }

    /**
     * Quem tem acesso restrito não vê os atendimentos sem plano. Sem nenhuma autorização, a condição é
     * sempre falsa.
     */
    static Specification<Atendimento> noEscopo(Escopo escopo) {
        return (atendimento, consulta, criterios) -> escopo.irrestrito() ? criterios.conjunction()
                : criterios.or(escopo.autorizacoes().stream()
                        .map(item -> criterios.and(criterios.isNotNull(atendimento.get("planoId")),
                                item.planoId() == null ? criterios.conjunction()
                                        : criterios.equal(atendimento.get("planoId"), item.planoId()),
                                item.patrocinadorId() == null ? criterios.conjunction()
                                        : criterios.equal(atendimento.get("patrocinadorId"), item.patrocinadorId())))
                        .toArray(Predicate[]::new));
    }

    static Specification<Atendimento> pendentes() {
        return (atendimento, consulta, criterios) ->
                criterios.notEqual(atendimento.get("situacao"), Situacao.CONCLUIDO);
    }

    static Specification<Atendimento> atrasados(LocalDate hoje) {
        return pendentes().and((atendimento, consulta, criterios) ->
                criterios.lessThan(atendimento.<LocalDate>get("prazo"), hoje));
    }

    static Specification<Atendimento> concluidosDesde(LocalDate data) {
        return (atendimento, consulta, criterios) ->
                criterios.greaterThanOrEqualTo(atendimento.<LocalDate>get("dataConclusao"), data);
    }

    static Specification<Atendimento> noPrazo() {
        return (atendimento, consulta, criterios) -> criterios.lessThanOrEqualTo(
                atendimento.<LocalDate>get("dataConclusao"), atendimento.<LocalDate>get("prazo"));
    }

    /** Compara um campo simples; valor nulo não filtra. */
    static Specification<Atendimento> igual(String campo, Object valor) {
        return (atendimento, consulta, criterios) -> valor == null ? criterios.conjunction()
                : criterios.equal(atendimento.get(campo), valor);
    }

    static Specification<Atendimento> comAssunto(UUID assuntoId) {
        return (atendimento, consulta, criterios) -> assuntoId == null ? criterios.conjunction()
                : criterios.equal(atendimento.get("assunto").get("id"), assuntoId);
    }

    /** Parte do nome da pessoa atendida ou de quem a representa. */
    static Specification<Atendimento> porNome(String parte) {
        // Faz os curingas do SQL serem pesquisados como texto comum.
        String padrao = "%" + parte.toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%")
                .replace("_", "\\_") + "%";
        return (atendimento, consulta, criterios) -> parte.isEmpty() ? criterios.conjunction()
                : criterios.or(criterios.like(criterios.lower(atendimento.get("nome")), padrao, '\\'),
                        criterios.like(criterios.lower(atendimento.get("representante")), padrao, '\\'));
    }
}
