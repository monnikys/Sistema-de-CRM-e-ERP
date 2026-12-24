package br.com.sistemacrmerp.cobranca.interno;

import java.time.LocalDate;
import java.util.Locale;

import br.com.sistemacrmerp.acesso.Escopo;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

/**
 * Condições das consultas de cobrança. Um filtro nulo ou vazio é ignorado; o escopo do usuário, nunca.
 */
final class FiltroCobranca {

    private FiltroCobranca() {
    }

    /** Sem nenhuma autorização, a condição é sempre falsa. */
    static Specification<Cobranca> noEscopo(Escopo escopo) {
        return (cobranca, consulta, criterios) -> escopo.irrestrito() ? criterios.conjunction()
                : criterios.or(escopo.autorizacoes().stream()
                        .map(item -> criterios.and(
                                item.planoId() == null ? criterios.conjunction()
                                        : criterios.equal(cobranca.get("planoId"), item.planoId()),
                                item.patrocinadorId() == null ? criterios.conjunction()
                                        : criterios.equal(cobranca.get("patrocinadorId"), item.patrocinadorId())))
                        .toArray(Predicate[]::new));
    }

    /** Compara um campo simples; valor nulo não filtra. */
    static Specification<Cobranca> igual(String campo, Object valor) {
        return (cobranca, consulta, criterios) -> valor == null ? criterios.conjunction()
                : criterios.equal(cobranca.get(campo), valor);
    }

    static Specification<Cobranca> abertas() {
        return igual("situacao", SituacaoCobranca.ABERTA);
    }

    static Specification<Cobranca> vencidas(LocalDate hoje) {
        return abertas().and((cobranca, consulta, criterios) ->
                criterios.lessThan(cobranca.<LocalDate>get("limitePagamento"), hoje));
    }

    /** Vencidas há mais dias do que o plano tolera e ainda sem notificação. */
    static Specification<Cobranca> aNotificar(LocalDate hoje) {
        return vencidas(hoje).and((cobranca, consulta, criterios) -> criterios.and(
                criterios.isNull(cobranca.get("notificadaEm")),
                criterios.lessThanOrEqualTo(cobranca.<LocalDate>get("notificarEm"), hoje)));
    }

    static Specification<Cobranca> porNome(String parte) {
        // Faz os curingas do SQL serem pesquisados como texto comum.
        String padrao = "%" + parte.toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%")
                .replace("_", "\\_") + "%";
        return (cobranca, consulta, criterios) -> parte.isEmpty() ? criterios.conjunction()
                : criterios.like(criterios.lower(cobranca.get("nome")), padrao, '\\');
    }
}
