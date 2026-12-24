package br.com.sistemacrmerp.cobranca.interno;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import br.com.sistemacrmerp.acesso.ControleAcesso;
import br.com.sistemacrmerp.auditoria.Acao;
import br.com.sistemacrmerp.auditoria.TrilhaAuditoria;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.DevedorSaida;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.PainelSaida;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.Total;
import br.com.sistemacrmerp.comum.Pagina;
import br.com.sistemacrmerp.estrutura.ConsultaEstrutura;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Totais da cobrança e relação de quem está em atraso.
 */
@Service
@Transactional
class PainelCobrancaServico {

    private final EntityManager banco;
    private final CobrancaRepositorio cobrancas;
    private final ConsultaEstrutura estrutura;
    private final ControleAcesso acesso;
    private final TrilhaAuditoria trilha;
    private final Clock relogio;

    PainelCobrancaServico(EntityManager banco, CobrancaRepositorio cobrancas, ConsultaEstrutura estrutura,
            ControleAcesso acesso, TrilhaAuditoria trilha, Clock relogio) {
        this.banco = banco;
        this.cobrancas = cobrancas;
        this.estrutura = estrutura;
        this.acesso = acesso;
        this.trilha = trilha;
        this.relogio = relogio;
    }

    /** Só há totais, sem dados pessoais; por isso, a consulta não é auditada. */
    @Transactional(readOnly = true)
    public PainelSaida painel() {
        LocalDate hoje = LocalDate.now(relogio);
        Specification<Cobranca> visiveis = FiltroCobranca.noEscopo(acesso.escopoAtual());
        Specification<Cobranca> vencidas = visiveis.and(FiltroCobranca.vencidas(hoje));
        Total todasVencidas = total(vencidas);
        Total abertas = total(visiveis.and(FiltroCobranca.abertas()));
        return new PainelSaida(
                new Total(abertas.quantidade() - todasVencidas.quantidade(),
                        abertas.saldo().subtract(todasVencidas.saldo())),
                todasVencidas,
                total(vencidas.and(atraso(hoje, 0, 30))),
                total(vencidas.and(atraso(hoje, 31, 60))),
                total(vencidas.and(atraso(hoje, 61, 90))),
                total(vencidas.and(atraso(hoje, 91, 100_000))),
                cobrancas.count(visiveis.and(FiltroCobranca.aNotificar(hoje))),
                recebido(visiveis, hoje));
    }

    /** Dias corridos desde o vencimento. */
    private static Specification<Cobranca> atraso(LocalDate hoje, int de, int ate) {
        return (cobranca, consulta, criterios) -> criterios.between(cobranca.<LocalDate>get("vencimento"),
                hoje.minusDays(ate), hoje.minusDays(de));
    }

    private Total total(Specification<Cobranca> filtro) {
        CriteriaBuilder criterios = banco.getCriteriaBuilder();
        CriteriaQuery<Tuple> consulta = criterios.createTupleQuery();
        Root<Cobranca> cobranca = consulta.from(Cobranca.class);
        consulta.multiselect(criterios.count(cobranca), criterios.sum(cobranca.<BigDecimal>get("saldo")))
                .where(filtro.toPredicate(cobranca, consulta, criterios));
        Tuple linha = banco.createQuery(consulta).getSingleResult();
        return new Total(linha.get(0, Long.class), zeroSeNulo(linha.get(1, BigDecimal.class)));
    }

    private BigDecimal recebido(Specification<Cobranca> filtro, LocalDate hoje) {
        CriteriaBuilder criterios = banco.getCriteriaBuilder();
        CriteriaQuery<BigDecimal> consulta = criterios.createQuery(BigDecimal.class);
        Root<Cobranca> cobranca = consulta.from(Cobranca.class);
        Join<Cobranca, Recebimento> recebimento = cobranca.join("recebimentos");
        consulta.select(criterios.sum(recebimento.<BigDecimal>get("valor")))
                .where(filtro.toPredicate(cobranca, consulta, criterios),
                        criterios.isNull(recebimento.get("estornadoEm")),
                        criterios.between(recebimento.<LocalDate>get("data"), hoje.withDayOfMonth(1), hoje));
        return zeroSeNulo(banco.createQuery(consulta).getSingleResult());
    }

    /** Um registro por devedor e plano, do atraso mais antigo ao mais recente. */
    public Pagina<DevedorSaida> inadimplencia(int numero) {
        LocalDate hoje = LocalDate.now(relogio);
        CriteriaBuilder criterios = banco.getCriteriaBuilder();
        CriteriaQuery<Tuple> consulta = criterios.createTupleQuery();
        Root<Cobranca> cobranca = consulta.from(Cobranca.class);
        Path<UUID> pessoa = cobranca.get("pessoaId");
        Path<UUID> plano = cobranca.get("planoId");
        Path<UUID> patrocinador = cobranca.get("patrocinadorId");
        Expression<LocalDate> desde = criterios.least(cobranca.<LocalDate>get("vencimento"));
        Expression<String> nome = criterios.greatest(cobranca.<String>get("nome"));
        consulta.multiselect(pessoa, nome, plano, patrocinador, criterios.count(cobranca),
                        criterios.sum(cobranca.<BigDecimal>get("saldo")), desde,
                        contar(criterios, criterios.isNull(cobranca.get("notificadaEm"))),
                        contar(criterios, criterios.lessThan(cobranca.<LocalDate>get("regularizarAte"), hoje)))
                .where(FiltroCobranca.noEscopo(acesso.escopoAtual()).and(FiltroCobranca.vencidas(hoje))
                        .toPredicate(cobranca, consulta, criterios))
                .groupBy(pessoa, plano, patrocinador)
                .orderBy(criterios.asc(desde), criterios.asc(nome), criterios.asc(plano), criterios.asc(patrocinador));
        List<Tuple> devedores = banco.createQuery(consulta).getResultList();
        int tamanho = CobrancaServico.TAMANHO_PAGINA;
        List<DevedorSaida> itens = devedores.stream().skip((long) numero * tamanho).limit(tamanho)
                .map(this::devedor).toList();
        trilha.registrar(Acao.CONSULTA, "inadimplencia", null,
                itens.stream().map(DevedorSaida::pessoaId).filter(Objects::nonNull).distinct().toList(),
                Map.of("pagina", numero, "total", devedores.size()));
        return new Pagina<>(itens, numero, tamanho, devedores.size());
    }

    private DevedorSaida devedor(Tuple linha) {
        UUID plano = linha.get(2, UUID.class);
        UUID patrocinador = linha.get(3, UUID.class);
        return new DevedorSaida(linha.get(0, UUID.class), linha.get(1, String.class), plano,
                estrutura.nomePlano(plano), patrocinador, estrutura.nomePatrocinador(patrocinador),
                linha.get(4, Long.class), linha.get(5, BigDecimal.class), linha.get(6, LocalDate.class),
                linha.get(7, Long.class), linha.get(8, Long.class));
    }

    private static Expression<Long> contar(CriteriaBuilder criterios, Predicate condicao) {
        return criterios.sum(criterios.<Long>selectCase().when(condicao, 1L).otherwise(0L));
    }

    private static BigDecimal zeroSeNulo(BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO : valor;
    }
}
