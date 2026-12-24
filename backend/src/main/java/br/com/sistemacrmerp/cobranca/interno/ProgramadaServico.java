package br.com.sistemacrmerp.cobranca.interno;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import br.com.sistemacrmerp.acesso.ControleAcesso;
import br.com.sistemacrmerp.acesso.Escopo;
import br.com.sistemacrmerp.auditoria.Acao;
import br.com.sistemacrmerp.auditoria.Diferencas;
import br.com.sistemacrmerp.auditoria.TrilhaAuditoria;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.GeracaoEntrada;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.GeracaoSaida;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.ProgramadaEntrada;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.ProgramadaSaida;
import br.com.sistemacrmerp.comum.ConflitoExcecao;
import br.com.sistemacrmerp.comum.NaoEncontradoExcecao;
import br.com.sistemacrmerp.comum.RegraNegocioExcecao;
import br.com.sistemacrmerp.estrutura.ConsultaEstrutura;
import br.com.sistemacrmerp.pessoas.ConsultaPessoas;
import br.com.sistemacrmerp.pessoas.ConsultaPessoas.InscritoNoPlano;
import br.com.sistemacrmerp.pessoas.ConsultaPessoas.PlanoInscrito;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Valores mensais programados e a geração das cobranças de cada competência.
 */
@Service
@Transactional
class ProgramadaServico {

    private final ProgramadaRepositorio programadas;
    private final CobrancaRepositorio cobrancas;
    private final RegraServico regras;
    private final Devedores devedores;
    private final ConsultaPessoas pessoas;
    private final ConsultaEstrutura estrutura;
    private final ControleAcesso acesso;
    private final TrilhaAuditoria trilha;
    private final Clock relogio;

    ProgramadaServico(ProgramadaRepositorio programadas, CobrancaRepositorio cobrancas, RegraServico regras,
            Devedores devedores, ConsultaPessoas pessoas, ConsultaEstrutura estrutura, ControleAcesso acesso,
            TrilhaAuditoria trilha, Clock relogio) {
        this.programadas = programadas;
        this.cobrancas = cobrancas;
        this.regras = regras;
        this.devedores = devedores;
        this.pessoas = pessoas;
        this.estrutura = estrutura;
        this.acesso = acesso;
        this.trilha = trilha;
        this.relogio = relogio;
    }

    public List<ProgramadaSaida> daPessoa(UUID pessoaId) {
        devedores.pessoaVisivel(pessoaId);
        Escopo escopo = acesso.escopoAtual();
        List<ProgramadaSaida> itens = programadas.findAllByPessoaIdOrderByInicio(pessoaId).stream()
                .filter(item -> escopo.permite(item.planoId, item.patrocinadorId)).map(this::saida).toList();
        trilha.registrar(Acao.CONSULTA, "cobranca-programada", null, List.of(pessoaId), Map.of("total", itens.size()));
        return itens;
    }

    public ProgramadaSaida criar(ProgramadaEntrada dados) {
        acesso.exigirPermissao(dados.planoId(), dados.patrocinadorId(), "cobranca-programada");
        PlanoInscrito inscricao = devedores.inscricao(dados.pessoaId(), dados.planoId(), dados.patrocinadorId());
        if (inscricao.desligado()) {
            throw new RegraNegocioExcecao("A pessoa foi desligada deste plano.");
        }
        if (programadas.existsByPessoaIdAndPlanoIdAndPatrocinadorId(dados.pessoaId(), dados.planoId(),
                dados.patrocinadorId())) {
            throw new ConflitoExcecao("Já há uma cobrança mensal para esta inscrição. Altere a existente.");
        }
        CobrancaProgramada item = new CobrancaProgramada();
        item.pessoaId = dados.pessoaId();
        item.planoId = dados.planoId();
        item.patrocinadorId = dados.patrocinadorId();
        return gravar(item, dados, null);
    }

    public ProgramadaSaida alterar(UUID id, ProgramadaEntrada dados) {
        CobrancaProgramada item = programadas.findById(id)
                .orElseThrow(() -> new NaoEncontradoExcecao("Cobrança mensal não encontrada."));
        acesso.exigirPermissao(item.planoId, item.patrocinadorId, "cobranca-programada");
        ConflitoExcecao.verificarVersao(item.versao, dados.versao());
        if (!item.pessoaId.equals(dados.pessoaId()) || !item.planoId.equals(dados.planoId())
                || !item.patrocinadorId.equals(dados.patrocinadorId())) {
            throw new RegraNegocioExcecao("A pessoa e o plano de uma cobrança mensal não podem ser trocados.");
        }
        return gravar(item, dados, saida(item));
    }

    private ProgramadaSaida gravar(CobrancaProgramada item, ProgramadaEntrada dados, ProgramadaSaida antes) {
        Devedores.exigirValor(dados.composicao());
        if (dados.fim() != null && dados.fim().isBefore(dados.inicio())) {
            throw new RegraNegocioExcecao("A última competência não pode ser anterior à primeira.");
        }
        item.composicao = dados.composicao();
        item.inicio = dados.inicio().atDay(1);
        item.fim = dados.fim() == null ? null : dados.fim().atDay(1);
        ProgramadaSaida depois = saida(programadas.saveAndFlush(item));
        trilha.registrar(antes == null ? Acao.INCLUSAO : Acao.ALTERACAO, "cobranca-programada", item.id,
                List.of(item.pessoaId), Map.of("campos", Diferencas.campos(antes, depois)));
        return depois;
    }

    /**
     * Emite as cobranças de uma competência para todos os valores programados no plano. Pode ser repetida:
     * só gera o que falta, e não refaz o que foi cancelado.
     */
    public GeracaoSaida gerar(GeracaoEntrada dados) {
        acesso.exigirAcessoTotal("cobranca");
        YearMonth competencia = dados.competencia();
        if (competencia.isAfter(YearMonth.now(relogio).plusMonths(1))) {
            throw new RegraNegocioExcecao("Só é possível gerar até a competência do mês seguinte.");
        }
        RegraCobranca regra = regras.doPlano(dados.planoId());
        LocalDate vencimento = regra.vencimento(competencia);
        if (DiasUteis.ajustar(vencimento).isBefore(LocalDate.now(relogio))) {
            throw new RegraNegocioExcecao("O vencimento desta competência já passou, e as cobranças nasceriam em"
                    + " atraso. Emita cobranças avulsas, com outro vencimento.");
        }
        LocalDate mes = competencia.atDay(1);
        List<CobrancaProgramada> vigentes = programadas.vigentes(dados.planoId(), mes);
        Set<UUID> geradas = cobrancas.jaGeradas(dados.planoId(), mes);
        Map<Inscrito, String> nomes = pessoas.inscritos(dados.planoId()).stream()
                .collect(Collectors.toMap(Inscrito::de, InscritoNoPlano::nome));

        List<Cobranca> novas = new ArrayList<>();
        int semInscricao = 0;
        for (CobrancaProgramada item : vigentes) {
            if (geradas.contains(item.id)) {
                continue;
            }
            String nome = nomes.get(new Inscrito(item.pessoaId, item.patrocinadorId));
            if (nome == null) {
                semInscricao++;
                continue;
            }
            Cobranca cobranca = new Cobranca();
            cobranca.programadaId = item.id;
            cobranca.pessoaId = item.pessoaId;
            cobranca.nome = nome;
            cobranca.planoId = item.planoId;
            cobranca.patrocinadorId = item.patrocinadorId;
            cobranca.competencia = mes;
            cobranca.composicao = item.composicao;
            cobranca.aplicar(regra, vencimento);
            novas.add(cobranca);
        }
        BigDecimal valor = novas.stream().map(Cobranca::valor).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (!dados.simular() && !novas.isEmpty()) {
            devedores.emitir(novas);
            trilha.registrar(Acao.INCLUSAO, "cobranca", null,
                    novas.stream().map(item -> item.pessoaId).distinct().toList(),
                    Map.of("geracao", competencia.toString(), "planoId", dados.planoId(), "total", novas.size()));
        }
        return new GeracaoSaida(dados.simular(), competencia, vencimento, novas.size(), valor,
                (int) vigentes.stream().map(item -> item.id).filter(geradas::contains).count(), semInscricao);
    }

    private record Inscrito(UUID pessoaId, UUID patrocinadorId) {

        static Inscrito de(InscritoNoPlano item) {
            return new Inscrito(item.pessoaId(), item.patrocinadorId());
        }
    }

    private ProgramadaSaida saida(CobrancaProgramada item) {
        return new ProgramadaSaida(item.id, item.pessoaId, item.planoId, estrutura.nomePlano(item.planoId),
                item.patrocinadorId, estrutura.nomePatrocinador(item.patrocinadorId), item.composicao,
                item.composicao.total(), YearMonth.from(item.inicio),
                item.fim == null ? null : YearMonth.from(item.fim), item.versao);
    }
}
