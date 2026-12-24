package br.com.sistemacrmerp.adesao.interno;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import br.com.sistemacrmerp.acesso.Escopo;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

/**
 * Condições das consultas do CRM de adesão. Um filtro nulo ou vazio é ignorado; o escopo do usuário, nunca.
 */
final class FiltroAdesao {

    private FiltroAdesao() {
    }

    static Specification<Oportunidade> oportunidades(Escopo escopo, UUID planoId, String responsavel) {
        return (oportunidade, consulta, criterios) ->
                visiveis(oportunidade, criterios, escopo, planoId, responsavel);
    }

    static Specification<Oportunidade> naEtapa(Etapa etapa) {
        return (oportunidade, consulta, criterios) -> etapa == null ? criterios.conjunction()
                : criterios.equal(oportunidade.get("etapa"), etapa);
    }

    static Specification<Oportunidade> comMotivo(MotivoPerda motivo) {
        return (oportunidade, consulta, criterios) -> criterios.equal(oportunidade.get("motivoPerda"), motivo);
    }

    static Specification<Oportunidade> porNome(String parte) {
        // Faz os curingas do SQL serem pesquisados como texto comum.
        String padrao = "%" + parte.toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%")
                .replace("_", "\\_") + "%";
        return (oportunidade, consulta, criterios) ->
                criterios.like(criterios.lower(oportunidade.get("nome")), padrao, '\\');
    }

    /** Atividades pendentes de pessoas que ainda estão no funil. */
    static Specification<Atividade> pendentes(Escopo escopo, String responsavel) {
        return (atividade, consulta, criterios) -> {
            Path<Oportunidade> oportunidade = atividade.get("oportunidade");
            return criterios.and(criterios.isNull(atividade.get("concluidaEm")),
                    criterios.not(oportunidade.get("etapa").in(List.of(Etapa.ADERIU, Etapa.PERDIDA))),
                    visiveis(oportunidade, criterios, escopo, null, responsavel));
        };
    }

    private static Predicate visiveis(Path<Oportunidade> oportunidade, CriteriaBuilder criterios, Escopo escopo,
            UUID planoId, String responsavel) {
        return criterios.and(
                planoId == null ? criterios.conjunction() : criterios.equal(oportunidade.get("planoId"), planoId),
                responsavel == null ? criterios.conjunction()
                        : criterios.equal(oportunidade.get("responsavel"), responsavel),
                escopo.irrestrito() ? criterios.conjunction() : noEscopo(oportunidade, criterios, escopo));
    }

    /** Sem nenhuma autorização, a condição é sempre falsa. */
    private static Predicate noEscopo(Path<Oportunidade> oportunidade, CriteriaBuilder criterios, Escopo escopo) {
        return criterios.or(escopo.autorizacoes().stream()
                .map(item -> criterios.and(
                        item.planoId() == null ? criterios.conjunction()
                                : criterios.equal(oportunidade.get("planoId"), item.planoId()),
                        item.patrocinadorId() == null ? criterios.conjunction()
                                : criterios.equal(oportunidade.get("patrocinadorId"), item.patrocinadorId())))
                .toArray(Predicate[]::new));
    }
}
