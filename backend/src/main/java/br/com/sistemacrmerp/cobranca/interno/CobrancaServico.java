package br.com.sistemacrmerp.cobranca.interno;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import br.com.sistemacrmerp.acesso.ControleAcesso;
import br.com.sistemacrmerp.auditoria.Acao;
import br.com.sistemacrmerp.auditoria.TrilhaAuditoria;
import br.com.sistemacrmerp.cobranca.ConsultaCobranca;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.AndamentoSaida;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.AtualizacaoEntrada;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.CobrancaEntrada;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.CobrancaResumo;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.CobrancaSaida;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.ContatoEntrada;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.DevidoSaida;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.MotivoEntrada;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.NotificacaoEntrada;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.PesquisaCobranca;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.RecebimentoEntrada;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.RecebimentoSaida;
import br.com.sistemacrmerp.cobranca.interno.Posicao.ExcedenteExcecao;
import br.com.sistemacrmerp.cobranca.interno.Posicao.Rateio;
import br.com.sistemacrmerp.comum.ConflitoExcecao;
import br.com.sistemacrmerp.comum.NaoEncontradoExcecao;
import br.com.sistemacrmerp.comum.Pagina;
import br.com.sistemacrmerp.comum.RegraNegocioExcecao;
import br.com.sistemacrmerp.estrutura.ConsultaEstrutura;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consulta, emissão avulsa, recebimentos e acompanhamento das cobranças. Toda consulta e toda
 * alteração ficam na trilha de auditoria, sem os valores.
 */
@Service
@Transactional
class CobrancaServico implements ConsultaCobranca {

    static final int TAMANHO_PAGINA = 20;
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final CobrancaRepositorio cobrancas;
    private final ProgramadaRepositorio programadas;
    private final RegraServico regras;
    private final Devedores devedores;
    private final ConsultaEstrutura estrutura;
    private final ControleAcesso acesso;
    private final TrilhaAuditoria trilha;
    private final Clock relogio;

    CobrancaServico(CobrancaRepositorio cobrancas, ProgramadaRepositorio programadas, RegraServico regras,
            Devedores devedores, ConsultaEstrutura estrutura, ControleAcesso acesso, TrilhaAuditoria trilha,
            Clock relogio) {
        this.cobrancas = cobrancas;
        this.programadas = programadas;
        this.regras = regras;
        this.devedores = devedores;
        this.estrutura = estrutura;
        this.acesso = acesso;
        this.trilha = trilha;
        this.relogio = relogio;
    }

    /** Em aberto, do vencimento mais antigo ao mais novo; pagas e canceladas, da mais recente à mais antiga. */
    public Pagina<CobrancaResumo> pesquisar(PesquisaCobranca pesquisa) {
        String texto = pesquisa.texto() == null ? "" : pesquisa.texto().strip();
        int numero = pesquisa.pagina() == null ? 0 : pesquisa.pagina();
        boolean porNumero = texto.matches("[0-9]{1,18}");
        Specification<Cobranca> filtro = FiltroCobranca.noEscopo(acesso.escopoAtual());
        Sort ordem = Sort.by("vencimento", "numero");
        if (porNumero) {
            // O número identifica uma só cobrança; os demais filtros poderiam escondê-la.
            filtro = filtro.and(FiltroCobranca.igual("numero", Long.valueOf(texto)));
        } else {
            SituacaoCobranca situacao = pesquisa.situacao() == null ? SituacaoCobranca.ABERTA : pesquisa.situacao();
            filtro = filtro.and(FiltroCobranca.porNome(texto))
                    .and(FiltroCobranca.igual("situacao", situacao))
                    .and(FiltroCobranca.igual("planoId", pesquisa.planoId()))
                    .and(FiltroCobranca.igual("competencia",
                            pesquisa.competencia() == null ? null : pesquisa.competencia().atDay(1)));
            if (Boolean.TRUE.equals(pesquisa.somenteVencidas())) {
                filtro = filtro.and(FiltroCobranca.vencidas(hoje()));
            }
            if (Boolean.TRUE.equals(pesquisa.somenteANotificar())) {
                filtro = filtro.and(FiltroCobranca.aNotificar(hoje()));
            }
            if (situacao != SituacaoCobranca.ABERTA) {
                ordem = Sort.by(Sort.Direction.DESC, "atualizadaEm", "numero");
            }
        }
        return listar(filtro, ordem, numero, porNumero ? "numero" : texto.isEmpty() ? "todas" : "nome");
    }

    /** Cobranças mostradas na ficha do participante, da mais recente à mais antiga. */
    public Pagina<CobrancaResumo> daPessoa(UUID pessoaId, int numero) {
        devedores.pessoaVisivel(pessoaId);
        return listar(FiltroCobranca.noEscopo(acesso.escopoAtual()).and(FiltroCobranca.igual("pessoaId", pessoaId)),
                Sort.by(Sort.Direction.DESC, "vencimento", "numero"), numero, "participante");
    }

    private Pagina<CobrancaResumo> listar(Specification<Cobranca> filtro, Sort ordem, int numero, String pesquisa) {
        Page<Cobranca> pagina = cobrancas.findAll(filtro, PageRequest.of(numero, TAMANHO_PAGINA, ordem));
        trilha.registrar(Acao.CONSULTA, "cobranca", null,
                pagina.stream().flatMap(item -> titulares(item).stream()).distinct().toList(),
                Map.of("pesquisa", pesquisa, "pagina", numero, "total", pagina.getTotalElements()));
        return new Pagina<>(pagina.stream().map(this::resumo).toList(), numero, TAMANHO_PAGINA,
                pagina.getTotalElements());
    }

    public CobrancaSaida buscar(UUID id) {
        Cobranca cobranca = localizar(id);
        auditar(Acao.CONSULTA, cobranca, Map.of());
        return saida(cobranca);
    }

    /** Emite uma cobrança avulsa, de um participante ou do patrocinador. */
    public CobrancaSaida criar(CobrancaEntrada dados) {
        acesso.exigirPermissao(dados.planoId(), dados.patrocinadorId(), "cobranca");
        Devedores.exigirValor(dados.composicao());
        if (dados.competencia().isAfter(YearMonth.now(relogio).plusMonths(1))) {
            throw new RegraNegocioExcecao("A competência não pode passar do mês seguinte.");
        }
        Cobranca cobranca = new Cobranca();
        if (dados.pessoaId() == null) {
            if (!estrutura.vinculados(dados.planoId(), dados.patrocinadorId())) {
                throw new RegraNegocioExcecao("O patrocinador não está vinculado a este plano.");
            }
            cobranca.nome = estrutura.nomePatrocinador(dados.patrocinadorId());
        } else {
            devedores.inscricao(dados.pessoaId(), dados.planoId(), dados.patrocinadorId());
            cobranca.pessoaId = dados.pessoaId();
            cobranca.nome = devedores.pessoaVisivel(dados.pessoaId()).nome();
        }
        cobranca.planoId = dados.planoId();
        cobranca.patrocinadorId = dados.patrocinadorId();
        cobranca.competencia = dados.competencia().atDay(1);
        cobranca.composicao = dados.composicao();
        cobranca.descricao = vazioParaNulo(dados.descricao());
        RegraCobranca regra = regras.doPlano(dados.planoId());
        LocalDate vencimento = dados.vencimento() == null ? regra.vencimento(dados.competencia()) : dados.vencimento();
        if (vencimento.isBefore(cobranca.competencia) || vencimento.isAfter(hoje().plusYears(1))) {
            throw new RegraNegocioExcecao("O vencimento não pode ser anterior à competência nem passar de um ano.");
        }
        cobranca.aplicar(regra, vencimento);
        devedores.emitir(List.of(cobranca));
        auditar(Acao.INCLUSAO, cobranca, Map.of());
        return saida(cobranca);
    }

    public CobrancaSaida registrarContato(UUID id, ContatoEntrada dados) {
        Cobranca cobranca = localizar(id);
        exigirAberta(cobranca);
        return andamento(cobranca, TipoAndamentoCobranca.CONTATO, dados.descricao().strip());
    }

    /** Registra a notificação enviada pelo fundo e abre o prazo para regularizar. */
    public CobrancaSaida notificar(UUID id, NotificacaoEntrada dados) {
        Cobranca cobranca = abertaParaAlterar(id, dados.versao());
        if (dados.data().isAfter(hoje()) || !dados.data().isAfter(cobranca.limitePagamento)) {
            throw new RegraNegocioExcecao("A notificação só pode ser feita depois do vencimento, até hoje.");
        }
        cobranca.notificadaEm = dados.data();
        cobranca.regularizarAte = dados.data().plusDays(cobranca.diasRegularizacao);
        return andamento(cobranca, TipoAndamentoCobranca.NOTIFICACAO, "Notificada em %s, com prazo até %s. %s"
                .formatted(DATA.format(cobranca.notificadaEm), DATA.format(cobranca.regularizarAte),
                        dados.descricao().strip()));
    }

    /**
     * Define a correção do valor em atraso, que substitui a anterior. É recusada depois do primeiro
     * recebimento, pois mudaria a forma como ele foi distribuído.
     */
    public CobrancaSaida atualizar(UUID id, AtualizacaoEntrada dados) {
        Cobranca cobranca = abertaParaAlterar(id, dados.versao());
        if (!cobranca.vencida(hoje())) {
            throw new RegraNegocioExcecao("Só uma cobrança vencida pode ter o valor atualizado.");
        }
        if (!cobranca.recebimentosValidos().isEmpty()) {
            throw new RegraNegocioExcecao("O valor não pode ser atualizado depois de um recebimento.");
        }
        BigDecimal anterior = cobranca.atualizacao;
        cobranca.atualizacao = dados.valor();
        cobranca.recalcular();
        return andamento(cobranca, TipoAndamentoCobranca.ATUALIZACAO, "De %s para %s. %s".formatted(reais(anterior),
                reais(dados.valor()), dados.motivo().strip()));
    }

    public CobrancaSaida receber(UUID id, RecebimentoEntrada dados) {
        Cobranca cobranca = abertaParaAlterar(id, dados.versao());
        LocalDate emissao = LocalDate.ofInstant(cobranca.criadaEm, relogio.getZone());
        LocalDate primeira = emissao.isBefore(cobranca.vencimento) ? emissao : cobranca.vencimento;
        if (dados.data().isAfter(hoje()) || dados.data().isBefore(primeira)) {
            throw new RegraNegocioExcecao("A data do pagamento deve estar entre %s e hoje."
                    .formatted(DATA.format(primeira)));
        }
        String identificacao = vazioParaNulo(dados.identificacao());
        if (identificacao != null && cobranca.recebimentosValidos().stream()
                .anyMatch(item -> identificacao.equals(item.identificacao))) {
            throw new ConflitoExcecao("Este documento já foi lançado nesta cobrança.");
        }
        Recebimento recebimento = new Recebimento();
        recebimento.cobranca = cobranca;
        recebimento.data = dados.data();
        recebimento.valor = dados.valor();
        recebimento.meio = dados.meio();
        recebimento.identificacao = identificacao;
        recebimento.registradoPor = acesso.loginAtual();
        recebimento.registradoEm = agora();
        cobranca.recebimentos.add(recebimento);
        try {
            cobranca.recalcular();
        } catch (ExcedenteExcecao excedente) {
            throw new RegraNegocioExcecao(excedente.recebimento == recebimento
                    ? ("O valor passa do devido na data do pagamento, que é de %s."
                            + " Lance até esse valor e trate a diferença com quem pagou.")
                            .formatted(reais(excedente.devido))
                    : ("Com este lançamento, o recebimento de %s passaria do devido."
                            + " Estorne-o antes e lance os dois na ordem.")
                            .formatted(DATA.format(excedente.recebimento.data)));
        }
        return andamento(cobranca, TipoAndamentoCobranca.RECEBIMENTO,
                "%s em %s.".formatted(reais(dados.valor()), DATA.format(dados.data())));
    }

    /** Desfaz um lançamento errado. O recebimento continua visível, marcado como estornado. */
    public CobrancaSaida estornar(UUID id, UUID recebimentoId, MotivoEntrada dados) {
        Cobranca cobranca = paraAlterar(id, dados.versao());
        Recebimento recebimento = cobranca.recebimentosValidos().stream()
                .filter(item -> item.id.equals(recebimentoId)).findFirst()
                .orElseThrow(() -> new NaoEncontradoExcecao("Recebimento não encontrado."));
        recebimento.estornadoPor = acesso.loginAtual();
        recebimento.estornadoEm = agora();
        cobranca.recalcular();
        return andamento(cobranca, TipoAndamentoCobranca.ESTORNO, "Recebimento de %s em %s. %s".formatted(
                reais(recebimento.valor), DATA.format(recebimento.data), dados.motivo().strip()));
    }

    public CobrancaSaida cancelar(UUID id, MotivoEntrada dados) {
        Cobranca cobranca = abertaParaAlterar(id, dados.versao());
        if (!cobranca.recebimentosValidos().isEmpty()) {
            throw new RegraNegocioExcecao("Estorne os recebimentos antes de cancelar a cobrança.");
        }
        cobranca.situacao = SituacaoCobranca.CANCELADA;
        cobranca.saldo = BigDecimal.ZERO;
        return andamento(cobranca, TipoAndamentoCobranca.CANCELAMENTO, dados.motivo().strip());
    }

    @Override
    @Transactional(readOnly = true)
    public CobrancasTitular porPessoa(UUID pessoaId) {
        return new CobrancasTitular(
                programadas.findAllByPessoaIdOrderByInicio(pessoaId).stream()
                        .map(item -> new ProgramadaTitular(estrutura.nomePlano(item.planoId), item.composicao.total(),
                                YearMonth.from(item.inicio), item.fim == null ? null : YearMonth.from(item.fim)))
                        .toList(),
                cobrancas.findAllByPessoaIdOrderByVencimento(pessoaId).stream()
                        .map(item -> new CobrancaTitular(item.numero, estrutura.nomePlano(item.planoId),
                                YearMonth.from(item.competencia), item.valor(), item.vencimento, item.situacao.name(),
                                item.saldo, item.descricao, item.notificadaEm,
                                item.recebimentos.stream().map(recebimento -> new RecebimentoTitular(recebimento.data,
                                        recebimento.valor, recebimento.meio.name(), recebimento.identificacao,
                                        recebimento.estornadoEm != null)).toList(),
                                item.andamentos.stream().map(andamento -> new AndamentoTitular(andamento.momento,
                                        andamento.tipo.name(), andamento.descricao)).toList()))
                        .toList());
    }

    private Cobranca abertaParaAlterar(UUID id, Long versao) {
        Cobranca cobranca = paraAlterar(id, versao);
        exigirAberta(cobranca);
        return cobranca;
    }

    private Cobranca paraAlterar(UUID id, Long versao) {
        Cobranca cobranca = localizar(id);
        ConflitoExcecao.verificarVersao(cobranca.versao, versao);
        return cobranca;
    }

    /** Fora do escopo, a resposta é igual à de um registro inexistente, mas a tentativa fica registrada. */
    private Cobranca localizar(UUID id) {
        Cobranca cobranca = cobrancas.findById(id).orElseThrow(CobrancaServico::naoEncontrada);
        if (!acesso.escopoAtual().permite(cobranca.planoId, cobranca.patrocinadorId)) {
            trilha.registrarNegativa("cobranca", id, Map.of("motivo", "fora do escopo"));
            throw naoEncontrada();
        }
        return cobranca;
    }

    private static void exigirAberta(Cobranca cobranca) {
        if (cobranca.situacao != SituacaoCobranca.ABERTA) {
            throw new RegraNegocioExcecao("A cobrança não está mais em aberto.");
        }
    }

    private CobrancaSaida andamento(Cobranca cobranca, TipoAndamentoCobranca tipo, String descricao) {
        AndamentoCobranca andamento = new AndamentoCobranca();
        andamento.cobranca = cobranca;
        andamento.ordem = cobranca.andamentos.size() + 1;
        andamento.tipo = tipo;
        andamento.descricao = descricao;
        andamento.autor = acesso.loginAtual();
        andamento.momento = agora();
        cobranca.andamentos.add(andamento);
        cobranca.atualizadaEm = agora();
        cobrancas.saveAndFlush(cobranca);
        auditar(Acao.ALTERACAO, cobranca, Map.of("andamento", tipo));
        return saida(cobranca);
    }

    private void auditar(Acao acao, Cobranca cobranca, Map<String, ?> detalhes) {
        trilha.registrar(acao, "cobranca", cobranca.id, titulares(cobranca), detalhes);
    }

    private static List<UUID> titulares(Cobranca cobranca) {
        return cobranca.pessoaId == null ? List.of() : List.of(cobranca.pessoaId);
    }

    /** O banco guarda microssegundos; truncar mantém o valor igual ao que será lido. */
    private Instant agora() {
        return relogio.instant().truncatedTo(ChronoUnit.MICROS);
    }

    private LocalDate hoje() {
        return LocalDate.now(relogio);
    }

    private static String vazioParaNulo(String valor) {
        return valor == null || valor.isBlank() ? null : valor.strip();
    }

    private static String reais(BigDecimal valor) {
        // O formato brasileiro separa o símbolo com um espaço que não quebra linha.
        return NumberFormat.getCurrencyInstance(Locale.of("pt", "BR")).format(valor).replace('\u00a0', ' ');
    }

    private CobrancaResumo resumo(Cobranca item) {
        return new CobrancaResumo(item.id, item.numero, item.pessoaId, item.nome, estrutura.nomePlano(item.planoId),
                YearMonth.from(item.competencia), item.valor(), item.vencimento, item.situacao, item.saldo,
                item.vencida(hoje()), item.notificadaEm);
    }

    private CobrancaSaida saida(Cobranca item) {
        Posicao posicao = item.posicao(hoje());
        Map<UUID, Rateio> rateios = posicao.rateios().stream()
                .collect(Collectors.toMap(rateio -> rateio.recebimento().id, Function.identity()));
        DevidoSaida devido = item.situacao != SituacaoCobranca.ABERTA ? null
                : new DevidoSaida(posicao.principal(), posicao.multa(), posicao.juros(), posicao.total());
        return new CobrancaSaida(item.id, item.numero, item.programadaId != null, item.pessoaId, item.nome,
                estrutura.nomePlano(item.planoId), estrutura.nomePatrocinador(item.patrocinadorId),
                YearMonth.from(item.competencia), item.composicao, item.atualizacao, item.valor(), item.descricao,
                item.vencimento, item.limitePagamento, item.multaPercentual, item.jurosMensal, item.situacao,
                item.vencida(hoje()), item.dataQuitacao, item.notificarEm, item.notificadaEm, item.regularizarAte,
                devido, item.criadaPor, item.criadaEm, item.versao,
                item.recebimentos.stream().map(recebimento -> saida(recebimento, rateios.get(recebimento.id))).toList(),
                item.andamentos.stream().map(andamento -> new AndamentoSaida(andamento.tipo, andamento.descricao,
                        andamento.autor, andamento.momento)).toList());
    }

    private static RecebimentoSaida saida(Recebimento item, Rateio rateio) {
        return new RecebimentoSaida(item.id, item.data, item.valor, item.meio, item.identificacao,
                rateio == null ? null : rateio.principal(), rateio == null ? null : rateio.multa(),
                rateio == null ? null : rateio.juros(), item.registradoPor, item.estornadoEm != null);
    }

    private static NaoEncontradoExcecao naoEncontrada() {
        return new NaoEncontradoExcecao("Cobrança não encontrada.");
    }
}
