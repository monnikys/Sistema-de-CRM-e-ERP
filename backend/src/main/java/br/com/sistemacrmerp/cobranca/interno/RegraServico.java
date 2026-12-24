package br.com.sistemacrmerp.cobranca.interno;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.com.sistemacrmerp.acesso.ControleAcesso;
import br.com.sistemacrmerp.auditoria.Acao;
import br.com.sistemacrmerp.auditoria.Diferencas;
import br.com.sistemacrmerp.auditoria.TrilhaAuditoria;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.RegraEntrada;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.RegraSaida;
import br.com.sistemacrmerp.comum.ConflitoExcecao;
import br.com.sistemacrmerp.comum.RegraNegocioExcecao;
import br.com.sistemacrmerp.estrutura.ConsultaEstrutura;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Condições de cobrança de cada plano. Não há valores padrão: quem os define é o regulamento.
 */
@Service
@Transactional
class RegraServico {

    private final RegraCobrancaRepositorio regras;
    private final ConsultaEstrutura estrutura;
    private final ControleAcesso acesso;
    private final TrilhaAuditoria trilha;

    RegraServico(RegraCobrancaRepositorio regras, ConsultaEstrutura estrutura, ControleAcesso acesso,
            TrilhaAuditoria trilha) {
        this.regras = regras;
        this.estrutura = estrutura;
        this.acesso = acesso;
        this.trilha = trilha;
    }

    /** As regras não têm dados pessoais e valem para todos os patrocinadores do plano. */
    @Transactional(readOnly = true)
    public List<RegraSaida> listar() {
        return regras.findAll().stream().map(RegraServico::saida).toList();
    }

    /** A mudança vale para as próximas cobranças; as já emitidas mantêm as condições anteriores. */
    public RegraSaida gravar(UUID planoId, RegraEntrada dados) {
        acesso.exigirAcessoTotal("regra-cobranca");
        // Recusa um plano que não existe.
        estrutura.nomePlano(planoId);
        RegraCobranca regra = regras.findById(planoId).orElse(null);
        RegraSaida antes = null;
        if (regra == null) {
            regra = new RegraCobranca();
            regra.planoId = planoId;
        } else {
            ConflitoExcecao.verificarVersao(regra.versao, dados.versao());
            antes = saida(regra);
        }
        regra.diaVencimento = dados.diaVencimento();
        regra.mesSeguinte = dados.mesSeguinte();
        regra.multaPercentual = dados.multaPercentual();
        regra.jurosMensal = dados.jurosMensal();
        regra.diasNotificacao = dados.diasNotificacao();
        regra.diasRegularizacao = dados.diasRegularizacao();
        RegraSaida depois = saida(regras.saveAndFlush(regra));
        trilha.registrar(antes == null ? Acao.INCLUSAO : Acao.ALTERACAO, "regra-cobranca", planoId, List.of(),
                Map.of("campos", Diferencas.valores(antes, depois)));
        return depois;
    }

    RegraCobranca doPlano(UUID planoId) {
        return regras.findById(planoId).orElseThrow(() ->
                new RegraNegocioExcecao("Defina a regra de cobrança do plano antes de cobrar."));
    }

    private static RegraSaida saida(RegraCobranca item) {
        return new RegraSaida(item.planoId, item.diaVencimento, item.mesSeguinte, item.multaPercentual,
                item.jurosMensal, item.diasNotificacao, item.diasRegularizacao, item.versao);
    }
}
