package br.com.sistemacrmerp.atendimento.interno;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.function.ToLongFunction;

import br.com.sistemacrmerp.acesso.ControleAcesso;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.PainelAssunto;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.PainelSaida;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Números do atendimento. Só há totais, sem dados pessoais; por isso, a consulta não é auditada.
 */
@Service
@Transactional(readOnly = true)
class PainelServico {

    static final int DIAS_DE_ALERTA = 3;
    static final int DIAS_DO_RESULTADO = 30;

    private final EntityManager banco;
    private final AtendimentoRepositorio atendimentos;
    private final ControleAcesso acesso;
    private final Clock relogio;

    PainelServico(EntityManager banco, AtendimentoRepositorio atendimentos, ControleAcesso acesso, Clock relogio) {
        this.banco = banco;
        this.atendimentos = atendimentos;
        this.acesso = acesso;
        this.relogio = relogio;
    }

    public PainelSaida painel() {
        LocalDate hoje = LocalDate.now(relogio);
        Specification<Atendimento> visiveis = FiltroAtendimento.noEscopo(acesso.escopoAtual());
        List<PainelAssunto> assuntos = porAssunto(visiveis.and(FiltroAtendimento.pendentes()), hoje);
        Specification<Atendimento> concluidos = visiveis.and(
                FiltroAtendimento.concluidosDesde(hoje.minusDays(DIAS_DO_RESULTADO)));
        return new PainelSaida(somar(assuntos, PainelAssunto::pendentes), somar(assuntos, PainelAssunto::atrasados),
                somar(assuntos, PainelAssunto::vencemEmBreve), atendimentos.count(concluidos),
                atendimentos.count(concluidos.and(FiltroAtendimento.noPrazo())), assuntos);
    }

    private static long somar(List<PainelAssunto> assuntos, ToLongFunction<PainelAssunto> valor) {
        return assuntos.stream().mapToLong(valor).sum();
    }

    private List<PainelAssunto> porAssunto(Specification<Atendimento> filtro, LocalDate hoje) {
        CriteriaBuilder criterios = banco.getCriteriaBuilder();
        CriteriaQuery<PainelAssunto> consulta = criterios.createQuery(PainelAssunto.class);
        Root<Atendimento> atendimento = consulta.from(Atendimento.class);
        Path<AssuntoAtendimento> assunto = atendimento.get("assunto");
        Path<LocalDate> prazo = atendimento.get("prazo");
        consulta.select(criterios.construct(PainelAssunto.class, assunto.get("id"), assunto.get("nome"),
                        criterios.count(atendimento), contar(criterios, criterios.lessThan(prazo, hoje)),
                        contar(criterios, criterios.between(prazo, hoje, hoje.plusDays(DIAS_DE_ALERTA)))))
                .where(filtro.toPredicate(atendimento, consulta, criterios))
                .groupBy(assunto.get("id"), assunto.get("nome"))
                .orderBy(criterios.asc(assunto.get("nome")));
        return banco.createQuery(consulta).getResultList();
    }

    private static Expression<Long> contar(CriteriaBuilder criterios, Predicate condicao) {
        return criterios.sum(criterios.<Long>selectCase().when(condicao, 1L).otherwise(0L));
    }
}
