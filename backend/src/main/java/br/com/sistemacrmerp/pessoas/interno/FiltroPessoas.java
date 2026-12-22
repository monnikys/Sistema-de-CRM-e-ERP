package br.com.sistemacrmerp.pessoas.interno;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import br.com.sistemacrmerp.acesso.Escopo;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

/**
 * Condições da pesquisa de pessoas: CPF exato ou parte do nome, plano e escopo do usuário.
 */
final class FiltroPessoas {

    private FiltroPessoas() {
    }

    static Specification<Pessoa> porCpf(String cpfIndice) {
        return (pessoa, consulta, criterios) -> criterios.equal(pessoa.get("cpfIndice"), cpfIndice);
    }

    static Specification<Pessoa> porNome(String parte) {
        String padrao = "%" + escapar(parte.toLowerCase(Locale.ROOT)) + "%";
        return (pessoa, consulta, criterios) -> criterios.like(criterios.lower(pessoa.get("nome")), padrao, '\\');
    }

    /** Exige uma inscrição que esteja, ao mesmo tempo, no plano pesquisado e no escopo do usuário. */
    static Specification<Pessoa> comInscricao(UUID planoId, Escopo escopo) {
        return (pessoa, consulta, criterios) -> {
            if (planoId == null && escopo.irrestrito()) {
                return criterios.conjunction();
            }
            Subquery<UUID> inscricoes = consulta.subquery(UUID.class);
            Join<Pessoa, Inscricao> inscricao = inscricoes.correlate(pessoa).join("inscricoes");
            List<Predicate> condicoes = new ArrayList<>();
            if (planoId != null) {
                condicoes.add(criterios.equal(inscricao.get("planoId"), planoId));
            }
            if (!escopo.irrestrito()) {
                condicoes.add(noEscopo(inscricao, escopo, criterios));
            }
            inscricoes.select(inscricao.get("id")).where(condicoes.toArray(Predicate[]::new));
            return criterios.exists(inscricoes);
        };
    }

    /** Sem nenhuma autorização, a condição é sempre falsa. */
    private static Predicate noEscopo(Join<Pessoa, Inscricao> inscricao, Escopo escopo, CriteriaBuilder criterios) {
        return criterios.or(escopo.autorizacoes().stream()
                .map(item -> criterios.and(
                        item.planoId() == null ? criterios.conjunction()
                                : criterios.equal(inscricao.get("planoId"), item.planoId()),
                        item.patrocinadorId() == null ? criterios.conjunction()
                                : criterios.equal(inscricao.get("patrocinadorId"), item.patrocinadorId())))
                .toArray(Predicate[]::new));
    }

    /** Faz os curingas do SQL serem pesquisados como texto comum. */
    private static String escapar(String texto) {
        return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
