package br.com.sistemacrmerp.adesao.interno;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import br.com.sistemacrmerp.acesso.ControleAcesso;
import br.com.sistemacrmerp.adesao.ConsultaAdesao;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.AgendaItem;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.AtividadeEntrada;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.AtividadeSaida;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.ColunaFunil;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.ConclusaoEntrada;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.EtapaEntrada;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.FunilSaida;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.OportunidadeEntrada;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.OportunidadeResumo;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.OportunidadeSaida;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.PesquisaEntrada;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.PropostaSaida;
import br.com.sistemacrmerp.auditoria.Acao;
import br.com.sistemacrmerp.auditoria.Diferencas;
import br.com.sistemacrmerp.auditoria.TrilhaAuditoria;
import br.com.sistemacrmerp.comum.Cifrador;
import br.com.sistemacrmerp.comum.ConflitoExcecao;
import br.com.sistemacrmerp.comum.Cpf;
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
 * Funil de adesão: pessoas que podem aderir a um plano, contatos e agenda. Toda consulta e toda
 * alteração ficam registradas na trilha de auditoria, com a oportunidade no lugar do titular enquanto
 * a pessoa não for participante.
 */
@Service
@Transactional
class OportunidadeServico implements ConsultaAdesao {

    static final int TAMANHO_PAGINA = 20;
    static final int ITENS_POR_ETAPA = 10;

    private final OportunidadeRepositorio oportunidades;
    private final AtividadeRepositorio atividades;
    private final ConsultaEstrutura estrutura;
    private final ControleAcesso acesso;
    private final TrilhaAuditoria trilha;
    private final Cifrador cifrador;
    private final Clock relogio;

    OportunidadeServico(OportunidadeRepositorio oportunidades, AtividadeRepositorio atividades,
            ConsultaEstrutura estrutura, ControleAcesso acesso, TrilhaAuditoria trilha, Cifrador cifrador,
            Clock relogio) {
        this.oportunidades = oportunidades;
        this.atividades = atividades;
        this.estrutura = estrutura;
        this.acesso = acesso;
        this.trilha = trilha;
        this.cifrador = cifrador;
        this.relogio = relogio;
    }

    public FunilSaida funil(UUID planoId, boolean somenteMinhas) {
        Specification<Oportunidade> filtro = FiltroAdesao.oportunidades(acesso.escopoAtual(), planoId,
                responsavel(somenteMinhas));
        List<ColunaFunil> colunas = new ArrayList<>();
        for (Etapa etapa : Etapa.values()) {
            if (!etapa.encerrada()) {
                Page<Oportunidade> pagina = oportunidades.findAll(filtro.and(FiltroAdesao.naEtapa(etapa)),
                        PageRequest.of(0, ITENS_POR_ETAPA, Sort.by("atualizadaEm", "id")));
                colunas.add(new ColunaFunil(etapa, pagina.getTotalElements(),
                        pagina.stream().map(this::resumo).toList()));
            }
        }
        long perdidas = oportunidades.count(filtro.and(FiltroAdesao.naEtapa(Etapa.PERDIDA)));
        Map<MotivoPerda, Long> motivos = new EnumMap<>(MotivoPerda.class);
        if (perdidas > 0) {
            for (MotivoPerda motivo : MotivoPerda.values()) {
                long total = oportunidades.count(filtro.and(FiltroAdesao.comMotivo(motivo)));
                if (total > 0) {
                    motivos.put(motivo, total);
                }
            }
        }
        trilha.registrar(Acao.CONSULTA, "oportunidade", null,
                colunas.stream().flatMap(coluna -> coluna.itens().stream()).map(OportunidadeResumo::id).toList(),
                Map.of("pesquisa", "funil"));
        return new FunilSaida(colunas, oportunidades.count(filtro.and(FiltroAdesao.naEtapa(Etapa.ADERIU))),
                perdidas, motivos);
    }

    public Pagina<OportunidadeResumo> pesquisar(PesquisaEntrada pesquisa) {
        String texto = pesquisa.texto() == null ? "" : pesquisa.texto().strip();
        int numero = pesquisa.pagina() == null ? 0 : pesquisa.pagina();
        Page<Oportunidade> pagina = oportunidades.findAll(
                FiltroAdesao.oportunidades(acesso.escopoAtual(), pesquisa.planoId(),
                                responsavel(Boolean.TRUE.equals(pesquisa.somenteMinhas())))
                        .and(FiltroAdesao.naEtapa(pesquisa.etapa())).and(FiltroAdesao.porNome(texto)),
                PageRequest.of(numero, TAMANHO_PAGINA, Sort.by("nome", "id")));
        trilha.registrar(Acao.CONSULTA, "oportunidade", null,
                pagina.stream().flatMap(item -> titulares(item).stream()).toList(),
                Map.of("pesquisa", texto.isEmpty() ? "todos" : "nome", "pagina", numero,
                        "total", pagina.getTotalElements()));
        return new Pagina<>(pagina.stream().map(this::resumo).toList(), numero, TAMANHO_PAGINA,
                pagina.getTotalElements());
    }

    /** Atividades pendentes, da mais antiga para a mais recente. */
    public Pagina<AgendaItem> agenda(boolean somenteMinhas, int numero) {
        Page<Atividade> pagina = atividades.findAll(
                FiltroAdesao.pendentes(acesso.escopoAtual(), responsavel(somenteMinhas)),
                PageRequest.of(numero, TAMANHO_PAGINA, Sort.by("data", "id")));
        trilha.registrar(Acao.CONSULTA, "atividade", null,
                pagina.stream().map(atividade -> atividade.oportunidade.id).distinct().toList(),
                Map.of("pesquisa", "agenda", "pagina", numero));
        return new Pagina<>(pagina.stream().map(atividade -> {
            Oportunidade oportunidade = atividade.oportunidade;
            return new AgendaItem(oportunidade.id, oportunidade.nome, oportunidade.telefone, oportunidade.email,
                    oportunidade.responsavel, saida(atividade));
        }).toList(), numero, TAMANHO_PAGINA, pagina.getTotalElements());
    }

    public OportunidadeSaida buscar(UUID id) {
        Oportunidade oportunidade = localizar(id);
        auditar(Acao.CONSULTA, oportunidade, Map.of());
        return saida(oportunidade);
    }

    public OportunidadeSaida criar(OportunidadeEntrada dados) {
        Oportunidade oportunidade = new Oportunidade();
        oportunidade.etapa = Etapa.NOVA;
        oportunidade.criadaEm = agora();
        preencher(oportunidade, dados);
        gravar(oportunidade);
        auditar(Acao.INCLUSAO, oportunidade, Map.of());
        return saida(oportunidade);
    }

    public OportunidadeSaida alterar(UUID id, OportunidadeEntrada dados) {
        Oportunidade oportunidade = paraAlterar(id, dados.versao());
        exigirAberta(oportunidade);
        OportunidadeSaida antes = saida(oportunidade);
        oportunidade.propostaEmAndamento().ifPresent(proposta -> {
            if (proposta.situacao == SituacaoProposta.EM_ANALISE) {
                throw new RegraNegocioExcecao("A proposta está em análise. Aguarde a decisão para alterar os dados.");
            }
            if (!dados.planoId().equals(oportunidade.planoId)
                    || !dados.patrocinadorId().equals(oportunidade.patrocinadorId)) {
                throw new RegraNegocioExcecao(
                        "Cancele a proposta em andamento antes de trocar o plano ou o patrocinador.");
            }
        });
        preencher(oportunidade, dados);
        gravar(oportunidade);
        OportunidadeSaida depois = saida(oportunidade);
        auditar(Acao.ALTERACAO, oportunidade, Map.of("campos", Diferencas.campos(antes, depois)));
        return depois;
    }

    private void preencher(Oportunidade oportunidade, OportunidadeEntrada dados) {
        if (!dados.planoId().equals(oportunidade.planoId)
                || !dados.patrocinadorId().equals(oportunidade.patrocinadorId)) {
            acesso.exigirPermissao(dados.planoId(), dados.patrocinadorId(), "oportunidade");
            // Só há o que oferecer se o plano aceitar novas adesões hoje.
            estrutura.verificarInscricaoPermitida(dados.planoId(), dados.patrocinadorId(), hoje());
        }
        oportunidade.nome = dados.nome().strip();
        oportunidade.email = vazioParaNulo(dados.email());
        oportunidade.telefone = vazioParaNulo(dados.telefone());
        oportunidade.planoId = dados.planoId();
        oportunidade.patrocinadorId = dados.patrocinadorId();
        oportunidade.origem = dados.origem();
        String responsavel = vazioParaNulo(dados.responsavel());
        oportunidade.responsavel = responsavel == null ? acesso.loginAtual() : responsavel.toLowerCase(Locale.ROOT);
    }

    /** Move entre as etapas iniciais, registra a perda ou reabre uma oportunidade perdida. */
    public OportunidadeSaida mudarEtapa(UUID id, EtapaEntrada dados) {
        Oportunidade oportunidade = paraAlterar(id, dados.versao());
        Etapa anterior = oportunidade.etapa;
        if (anterior == Etapa.ADERIU) {
            throw new RegraNegocioExcecao("A pessoa já aderiu ao plano.");
        }
        if (dados.etapa() == Etapa.PERDIDA) {
            if (dados.motivo() == null) {
                throw new RegraNegocioExcecao("Informe o motivo da perda.");
            }
        } else if (!dados.etapa().manual()) {
            throw new RegraNegocioExcecao("Esta etapa é definida pelo andamento da proposta de adesão.");
        }
        if (oportunidade.propostaEmAndamento().isPresent()) {
            throw new RegraNegocioExcecao("Cancele a proposta em andamento antes de mudar a etapa.");
        }
        if (oportunidade.motivoPerda == MotivoPerda.NAO_QUER_CONTATO) {
            throw new RegraNegocioExcecao("A pessoa pediu para não ser contatada. Se ela procurar o fundo,"
                    + " registre uma nova oportunidade.");
        }
        oportunidade.etapa = dados.etapa();
        oportunidade.motivoPerda = dados.etapa() == Etapa.PERDIDA ? dados.motivo() : null;
        gravar(oportunidade);
        auditar(Acao.ALTERACAO, oportunidade, Map.of("etapa", Map.of("antes", anterior, "depois", oportunidade.etapa)));
        return saida(oportunidade);
    }

    public OportunidadeSaida incluirAtividade(UUID id, AtividadeEntrada dados) {
        Oportunidade oportunidade = localizar(id);
        exigirAberta(oportunidade);
        if (dados.concluida() && dados.data().isAfter(hoje())) {
            throw new RegraNegocioExcecao("Um contato já feito não pode ter data futura.");
        }
        Atividade atividade = new Atividade();
        atividade.oportunidade = oportunidade;
        atividade.tipo = dados.tipo();
        atividade.descricao = dados.descricao().strip();
        atividade.data = dados.data();
        atividade.criadaPor = acesso.loginAtual();
        if (dados.concluida()) {
            atividade.concluidaEm = agora();
            atividade.concluidaPor = atividade.criadaPor;
        }
        oportunidade.atividades.add(atividade);
        return gravarAtividade(Acao.INCLUSAO, oportunidade, atividade);
    }

    public OportunidadeSaida concluirAtividade(UUID id, UUID atividadeId, ConclusaoEntrada dados) {
        Oportunidade oportunidade = localizar(id);
        exigirAberta(oportunidade);
        Atividade atividade = oportunidade.atividades.stream().filter(item -> item.id.equals(atividadeId)).findFirst()
                .orElseThrow(() -> new NaoEncontradoExcecao("Atividade não encontrada."));
        if (atividade.concluidaEm != null) {
            throw new ConflitoExcecao("Esta atividade já foi concluída.");
        }
        atividade.concluidaEm = agora();
        atividade.concluidaPor = acesso.loginAtual();
        atividade.resultado = vazioParaNulo(dados.resultado());
        return gravarAtividade(Acao.ALTERACAO, oportunidade, atividade);
    }

    private OportunidadeSaida gravarAtividade(Acao acao, Oportunidade oportunidade, Atividade atividade) {
        gravar(oportunidade);
        trilha.registrar(acao, "atividade", oportunidade.id, titulares(oportunidade),
                Map.of("tipo", atividade.tipo, "concluida", atividade.concluidaEm != null));
        return saida(oportunidade);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdesaoTitular> porCpf(String cpf) {
        return oportunidades.porCpf(cifrador.indice(ColunaCpfProposta.CAMPO, Cpf.normalizar(cpf))).stream()
                .map(item -> new AdesaoTitular(estrutura.nomePlano(item.planoId),
                        estrutura.nomePatrocinador(item.patrocinadorId), item.nome, item.email, item.telefone,
                        item.origem.name(), item.etapa.name(), item.motivoPerda == null ? null : item.motivoPerda.name(),
                        item.atividades.stream().map(atividade -> new ContatoTitular(atividade.data,
                                atividade.tipo.name(), atividade.descricao, atividade.resultado)).toList(),
                        item.propostas.stream().map(proposta -> new PropostaTitular(proposta.numero,
                                proposta.situacao.name(), proposta.dataNascimento, proposta.matricula,
                                proposta.percentualContribuicao,
                                proposta.regimeTributario == null ? null : proposta.regimeTributario.name(),
                                proposta.dataAssinatura, proposta.motivo)).toList()))
                .toList();
    }

    /** Localiza a oportunidade e confere se ninguém a alterou desde a leitura. */
    Oportunidade paraAlterar(UUID id, Long versao) {
        Oportunidade oportunidade = localizar(id);
        ConflitoExcecao.verificarVersao(oportunidade.versao, versao);
        return oportunidade;
    }

    /** Fora do escopo, a resposta é igual à de um registro inexistente, mas a tentativa fica registrada. */
    private Oportunidade localizar(UUID id) {
        Oportunidade oportunidade = oportunidades.findById(id).orElseThrow(OportunidadeServico::naoEncontrada);
        if (!acesso.escopoAtual().permite(oportunidade.planoId, oportunidade.patrocinadorId)) {
            trilha.registrarNegativa("oportunidade", id, Map.of("motivo", "fora do escopo"));
            throw naoEncontrada();
        }
        return oportunidade;
    }

    void exigirAberta(Oportunidade oportunidade) {
        if (oportunidade.etapa.encerrada()) {
            throw new RegraNegocioExcecao("A oportunidade está encerrada e não pode ser alterada.");
        }
    }

    void gravar(Oportunidade oportunidade) {
        oportunidade.atualizadaEm = agora();
        oportunidades.saveAndFlush(oportunidade);
    }

    private void auditar(Acao acao, Oportunidade oportunidade, Map<String, ?> detalhes) {
        trilha.registrar(acao, "oportunidade", oportunidade.id, titulares(oportunidade), detalhes);
    }

    static List<UUID> titulares(Oportunidade oportunidade) {
        return oportunidade.pessoaId == null ? List.of(oportunidade.id)
                : List.of(oportunidade.id, oportunidade.pessoaId);
    }

    private String responsavel(boolean somenteMinhas) {
        return somenteMinhas ? acesso.loginAtual() : null;
    }

    /** O banco guarda microssegundos; truncar mantém o valor igual ao que será lido. */
    Instant agora() {
        return relogio.instant().truncatedTo(ChronoUnit.MICROS);
    }

    LocalDate hoje() {
        return LocalDate.now(relogio);
    }

    static String vazioParaNulo(String valor) {
        return valor == null || valor.isBlank() ? null : valor.strip();
    }

    private OportunidadeResumo resumo(Oportunidade item) {
        LocalDate proxima = item.etapa.encerrada() ? null : pendentes(item).map(atividade -> atividade.data)
                .min(Comparator.naturalOrder()).orElse(null);
        return new OportunidadeResumo(item.id, item.nome, item.planoId, item.patrocinadorId, item.etapa,
                item.responsavel, proxima, proxima != null && proxima.isBefore(hoje()), item.atualizadaEm);
    }

    private static Stream<Atividade> pendentes(Oportunidade oportunidade) {
        return oportunidade.atividades.stream().filter(atividade -> atividade.concluidaEm == null);
    }

    OportunidadeSaida saida(Oportunidade item) {
        return new OportunidadeSaida(item.id, item.nome, item.email, item.telefone, item.planoId,
                item.patrocinadorId, item.origem, item.etapa, item.motivoPerda, item.responsavel, item.pessoaId,
                item.criadaEm, item.versao, estrutura.beneficioDefinido(item.planoId),
                item.atividades.stream()
                        .sorted(Comparator.comparing((Atividade atividade) -> atividade.concluidaEm != null)
                                .thenComparing(atividade -> atividade.data, Comparator.reverseOrder()))
                        .map(this::saida).toList(),
                item.propostas.stream()
                        .sorted(Comparator.comparing((PropostaAdesao proposta) -> proposta.numero).reversed())
                        .map(OportunidadeServico::saida).toList());
    }

    private AtividadeSaida saida(Atividade item) {
        return new AtividadeSaida(item.id, item.tipo, item.descricao, item.data,
                item.concluidaEm == null && item.data.isBefore(hoje()), item.criadaPor, item.concluidaEm,
                item.concluidaPor, item.resultado);
    }

    private static PropostaSaida saida(PropostaAdesao item) {
        return new PropostaSaida(item.id, item.numero, item.situacao, Cpf.mascarar(item.cpf), item.dataNascimento,
                item.matricula, item.percentualContribuicao, item.regimeTributario, item.regulamento,
                item.dataAssinatura, item.enviadaPor, item.decididaPor, item.decididaEm, item.motivo);
    }

    private static NaoEncontradoExcecao naoEncontrada() {
        return new NaoEncontradoExcecao("Oportunidade não encontrada.");
    }
}
