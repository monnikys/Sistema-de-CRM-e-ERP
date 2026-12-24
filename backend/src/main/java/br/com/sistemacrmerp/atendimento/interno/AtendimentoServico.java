package br.com.sistemacrmerp.atendimento.interno;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import br.com.sistemacrmerp.acesso.ControleAcesso;
import br.com.sistemacrmerp.acesso.Escopo;
import br.com.sistemacrmerp.atendimento.ConsultaAtendimento;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.AndamentoEntrada;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.AndamentoSaida;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.AtendimentoEntrada;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.AtendimentoResumo;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.AtendimentoSaida;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.ClassificacaoEntrada;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.ConclusaoEntrada;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.EncaminhamentoEntrada;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.EsperaEntrada;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.PesquisaEntrada;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.PrazoEntrada;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.ReaberturaEntrada;
import br.com.sistemacrmerp.auditoria.Acao;
import br.com.sistemacrmerp.auditoria.TrilhaAuditoria;
import br.com.sistemacrmerp.comum.ConflitoExcecao;
import br.com.sistemacrmerp.comum.NaoEncontradoExcecao;
import br.com.sistemacrmerp.comum.Pagina;
import br.com.sistemacrmerp.comum.RegraNegocioExcecao;
import br.com.sistemacrmerp.estrutura.ConsultaEstrutura;
import br.com.sistemacrmerp.pessoas.ConsultaPessoas;
import br.com.sistemacrmerp.pessoas.ConsultaPessoas.PessoaInscrita;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registro, acompanhamento e resposta dos atendimentos. Toda consulta e toda alteração ficam
 * registradas na trilha de auditoria, com o atendimento no lugar do titular quando a pessoa não tem
 * cadastro.
 */
@Service
@Transactional
class AtendimentoServico implements ConsultaAtendimento {

    static final int TAMANHO_PAGINA = 20;
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final AtendimentoRepositorio atendimentos;
    private final AssuntoServico assuntos;
    private final ConsultaPessoas pessoas;
    private final ConsultaEstrutura estrutura;
    private final ControleAcesso acesso;
    private final TrilhaAuditoria trilha;
    private final Clock relogio;

    AtendimentoServico(AtendimentoRepositorio atendimentos, AssuntoServico assuntos, ConsultaPessoas pessoas,
            ConsultaEstrutura estrutura, ControleAcesso acesso, TrilhaAuditoria trilha, Clock relogio) {
        this.atendimentos = atendimentos;
        this.assuntos = assuntos;
        this.pessoas = pessoas;
        this.estrutura = estrutura;
        this.acesso = acesso;
        this.trilha = trilha;
        this.relogio = relogio;
    }

    /** Pendentes, do prazo mais próximo ao mais distante; concluídos, do mais recente ao mais antigo. */
    public Pagina<AtendimentoResumo> pesquisar(PesquisaEntrada pesquisa) {
        String texto = pesquisa.texto() == null ? "" : pesquisa.texto().strip();
        int numero = pesquisa.pagina() == null ? 0 : pesquisa.pagina();
        // Protocolo com ou sem o ponto: o ano e ao menos seis números.
        String digitos = texto.replaceAll("[.\\s]", "");
        boolean porProtocolo = digitos.matches("[0-9]{10,}");
        Specification<Atendimento> filtro = FiltroAtendimento.noEscopo(acesso.escopoAtual());
        Sort ordem = Sort.by("prazo", "protocolo");
        if (porProtocolo) {
            // O protocolo identifica um só atendimento; os demais filtros poderiam escondê-lo.
            filtro = filtro.and(FiltroAtendimento.igual("protocolo",
                    digitos.substring(0, 4) + "." + digitos.substring(4)));
        } else {
            filtro = filtro.and(FiltroAtendimento.porNome(texto))
                    .and(pesquisa.situacao() == null ? FiltroAtendimento.pendentes()
                            : FiltroAtendimento.igual("situacao", pesquisa.situacao()))
                    .and(FiltroAtendimento.comAssunto(pesquisa.assuntoId()))
                    .and(FiltroAtendimento.igual("tipo", pesquisa.tipo()))
                    .and(FiltroAtendimento.igual("responsavel",
                            Boolean.TRUE.equals(pesquisa.somenteMeus()) ? acesso.loginAtual() : null));
            if (Boolean.TRUE.equals(pesquisa.somenteAtrasados())) {
                filtro = filtro.and(FiltroAtendimento.atrasados(hoje()));
            }
            if (pesquisa.situacao() == Situacao.CONCLUIDO) {
                ordem = Sort.by(Sort.Direction.DESC, "dataConclusao", "atualizadoEm");
            }
        }
        return listar(filtro, ordem, numero, porProtocolo ? "protocolo" : texto.isEmpty() ? "todos" : "nome");
    }

    /** Histórico mostrado na ficha do participante, do mais recente ao mais antigo. */
    public Pagina<AtendimentoResumo> daPessoa(UUID pessoaId, int numero) {
        pessoaVisivel(pessoaId);
        return listar(FiltroAtendimento.noEscopo(acesso.escopoAtual())
                .and(FiltroAtendimento.igual("pessoaId", pessoaId)),
                Sort.by(Sort.Direction.DESC, "criadoEm", "id"), numero, "participante");
    }

    private Pagina<AtendimentoResumo> listar(Specification<Atendimento> filtro, Sort ordem, int numero,
            String pesquisa) {
        Page<Atendimento> pagina = atendimentos.findAll(filtro, PageRequest.of(numero, TAMANHO_PAGINA, ordem));
        trilha.registrar(Acao.CONSULTA, "atendimento", null,
                pagina.stream().flatMap(item -> titulares(item).stream()).distinct().toList(),
                Map.of("pesquisa", pesquisa, "pagina", numero, "total", pagina.getTotalElements()));
        return new Pagina<>(pagina.stream().map(this::resumo).toList(), numero, TAMANHO_PAGINA,
                pagina.getTotalElements());
    }

    public AtendimentoSaida buscar(UUID id) {
        Atendimento atendimento = localizar(id);
        auditar(Acao.CONSULTA, atendimento, Map.of());
        return saida(atendimento);
    }

    public AtendimentoSaida registrar(AtendimentoEntrada dados) {
        if (dados.recebidoEm().isAfter(hoje())) {
            throw new RegraNegocioExcecao("A data de recebimento não pode ser futura.");
        }
        Atendimento atendimento = new Atendimento();
        identificar(atendimento, dados);
        atendimento.representante = vazioParaNulo(dados.representante());
        atendimento.email = vazioParaNulo(dados.email());
        atendimento.telefone = vazioParaNulo(dados.telefone());
        atendimento.tipo = dados.tipo();
        atendimento.canal = dados.canal();
        atendimento.assunto = assuntos.ativo(dados.assuntoId());
        atendimento.descricao = dados.descricao().strip();
        atendimento.situacao = Situacao.ABERTO;
        String responsavel = vazioParaNulo(dados.responsavel());
        atendimento.responsavel = responsavel == null ? acesso.loginAtual() : responsavel.toLowerCase(Locale.ROOT);
        atendimento.recebidoEm = dados.recebidoEm();
        contarPrazo(atendimento, dados.recebidoEm());
        atendimento.criadoPor = acesso.loginAtual();
        atendimento.criadoEm = agora();
        atendimento.protocolo = "%d.%06d".formatted(hoje().getYear(), atendimentos.proximoNumero());
        String resposta = vazioParaNulo(dados.resposta());
        if (resposta != null) {
            concluir(atendimento, Resultado.ATENDIDO, resposta);
        }
        return gravar(Acao.INCLUSAO, atendimento, Map.of("tipo", atendimento.tipo, "situacao", atendimento.situacao));
    }

    /** Define a pessoa atendida e o plano, conferindo se o usuário pode atendê-la. */
    private void identificar(Atendimento atendimento, AtendimentoEntrada dados) {
        if ((dados.planoId() == null) != (dados.patrocinadorId() == null)) {
            throw new RegraNegocioExcecao("Informe o plano e o patrocinador juntos.");
        }
        if (dados.pessoaId() == null) {
            String nome = vazioParaNulo(dados.nome());
            if (nome == null) {
                throw new RegraNegocioExcecao("Informe o nome da pessoa atendida.");
            }
            if (dados.planoId() != null) {
                throw new RegraNegocioExcecao("Só informe o plano de quem tem cadastro.");
            }
            atendimento.nome = nome;
        } else {
            PessoaInscrita pessoa = pessoaVisivel(dados.pessoaId());
            if (dados.planoId() != null && pessoa.inscricoes().stream().noneMatch(inscricao ->
                    inscricao.planoId().equals(dados.planoId())
                            && inscricao.patrocinadorId().equals(dados.patrocinadorId()))) {
                throw new RegraNegocioExcecao("A pessoa não está inscrita neste plano por este patrocinador.");
            }
            atendimento.pessoaId = pessoa.id();
            atendimento.nome = pessoa.nome();
        }
        if (dados.planoId() == null) {
            // Sem plano, o registro ficaria fora do alcance de quem tem acesso restrito.
            acesso.exigirAcessoTotal("atendimento");
        } else {
            acesso.exigirPermissao(dados.planoId(), dados.patrocinadorId(), "atendimento");
        }
        atendimento.planoId = dados.planoId();
        atendimento.patrocinadorId = dados.patrocinadorId();
    }

    public AtendimentoSaida incluirAndamento(UUID id, AndamentoEntrada dados) {
        Atendimento atendimento = localizar(id);
        exigirPendente(atendimento);
        TipoAndamento tipo = dados.contato() ? TipoAndamento.CONTATO : TipoAndamento.ANOTACAO;
        return andamento(atendimento, tipo, dados.descricao());
    }

    public AtendimentoSaida encaminhar(UUID id, EncaminhamentoEntrada dados) {
        Atendimento atendimento = pendenteParaAlterar(id, dados.versao());
        String novo = dados.responsavel().strip().toLowerCase(Locale.ROOT);
        if (novo.equals(atendimento.responsavel)) {
            throw new RegraNegocioExcecao("O atendimento já está com este responsável.");
        }
        String descricao = "De %s para %s. %s".formatted(atendimento.responsavel, novo, dados.motivo().strip());
        atendimento.responsavel = novo;
        return andamento(atendimento, TipoAndamento.ENCAMINHAMENTO, descricao);
    }

    /** O prazo não para durante a espera, pois a norma o conta desde o pedido, sem prever suspensão. */
    public AtendimentoSaida mudarEspera(UUID id, EsperaEntrada dados) {
        Atendimento atendimento = pendenteParaAlterar(id, dados.versao());
        Situacao nova = dados.aguardando() ? Situacao.AGUARDANDO : Situacao.ABERTO;
        if (atendimento.situacao == nova) {
            throw new RegraNegocioExcecao("O atendimento já está nesta situação.");
        }
        atendimento.situacao = nova;
        return andamento(atendimento, dados.aguardando() ? TipoAndamento.ESPERA : TipoAndamento.RETOMADA,
                dados.motivo());
    }

    /** Corrige o tipo ou o assunto e recalcula o prazo, sempre a partir da mesma data. */
    public AtendimentoSaida classificar(UUID id, ClassificacaoEntrada dados) {
        Atendimento atendimento = pendenteParaAlterar(id, dados.versao());
        boolean mesmoAssunto = atendimento.assunto.id.equals(dados.assuntoId());
        if (mesmoAssunto && atendimento.tipo == dados.tipo()) {
            throw new RegraNegocioExcecao("Escolha outro tipo ou outro assunto.");
        }
        String anterior = "%s, %s".formatted(atendimento.assunto.nome, atendimento.tipo.nome);
        LocalDate prazoAnterior = atendimento.prazo;
        atendimento.tipo = dados.tipo();
        if (!mesmoAssunto) {
            atendimento.assunto = assuntos.ativo(dados.assuntoId());
        }
        contarPrazo(atendimento, atendimento.prazoDesde);
        return andamento(atendimento, TipoAndamento.CLASSIFICACAO,
                "De \"%s\" para \"%s, %s\". Prazo: de %s para %s.".formatted(anterior, atendimento.assunto.nome,
                        atendimento.tipo.nome, DATA.format(prazoAnterior), DATA.format(atendimento.prazo)));
    }

    public AtendimentoSaida alterarPrazo(UUID id, PrazoEntrada dados) {
        Atendimento atendimento = pendenteParaAlterar(id, dados.versao());
        if (dados.prazo().isBefore(hoje())) {
            throw new RegraNegocioExcecao("O novo prazo não pode estar no passado.");
        }
        if (!atendimento.tipo.aceita(atendimento.prazoDesde, dados.prazo())) {
            throw new RegraNegocioExcecao("Um pedido de informação deve ser respondido em até 30 dias"
                    + " (Resolução CNPC 32/2019).");
        }
        String descricao = "De %s para %s. %s".formatted(DATA.format(atendimento.prazo), DATA.format(dados.prazo()),
                dados.motivo().strip());
        atendimento.prazo = dados.prazo();
        return andamento(atendimento, TipoAndamento.PRAZO, descricao);
    }

    public AtendimentoSaida concluir(UUID id, ConclusaoEntrada dados) {
        Atendimento atendimento = pendenteParaAlterar(id, dados.versao());
        concluir(atendimento, dados.resultado(), dados.resposta().strip());
        return gravar(Acao.ALTERACAO, atendimento,
                Map.of("andamento", TipoAndamento.CONCLUSAO, "resultado", atendimento.resultado));
    }

    private void concluir(Atendimento atendimento, Resultado resultado, String resposta) {
        atendimento.situacao = Situacao.CONCLUIDO;
        atendimento.resultado = resultado;
        atendimento.resposta = resposta;
        atendimento.dataConclusao = hoje();
        // O texto também fica no histórico, pois uma reabertura limpa a resposta atual.
        incluir(atendimento, TipoAndamento.CONCLUSAO, resposta);
    }

    /** Volta a tratar um atendimento concluído, com novo prazo e o mesmo protocolo. */
    public AtendimentoSaida reabrir(UUID id, ReaberturaEntrada dados) {
        Atendimento atendimento = paraAlterar(id, dados.versao());
        if (atendimento.situacao != Situacao.CONCLUIDO) {
            throw new RegraNegocioExcecao("Só um atendimento concluído pode ser reaberto.");
        }
        atendimento.situacao = Situacao.ABERTO;
        atendimento.resultado = null;
        atendimento.resposta = null;
        atendimento.dataConclusao = null;
        contarPrazo(atendimento, hoje());
        return andamento(atendimento, TipoAndamento.REABERTURA, dados.motivo());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AtendimentoTitular> porPessoa(UUID pessoaId) {
        return atendimentos.findAllByPessoaIdOrderByCriadoEm(pessoaId).stream()
                .map(item -> new AtendimentoTitular(item.protocolo, item.recebidoEm, item.tipo.name(),
                        item.canal.name(), item.assunto.nome, nomePlano(item), item.representante, item.email,
                        item.telefone, item.descricao, item.situacao.name(),
                        item.resultado == null ? null : item.resultado.name(), item.resposta, item.dataConclusao,
                        item.andamentos.stream().map(andamento -> new AndamentoTitular(andamento.momento,
                                andamento.tipo.name(), andamento.descricao)).toList()))
                .toList();
    }

    private static void contarPrazo(Atendimento atendimento, LocalDate desde) {
        atendimento.prazoDesde = desde;
        atendimento.prazo = atendimento.tipo.prazo(desde, atendimento.assunto.prazoDias);
    }

    private Atendimento pendenteParaAlterar(UUID id, Long versao) {
        Atendimento atendimento = paraAlterar(id, versao);
        exigirPendente(atendimento);
        return atendimento;
    }

    private Atendimento paraAlterar(UUID id, Long versao) {
        Atendimento atendimento = localizar(id);
        ConflitoExcecao.verificarVersao(atendimento.versao, versao);
        return atendimento;
    }

    /** Fora do escopo, a resposta é igual à de um registro inexistente, mas a tentativa fica registrada. */
    private Atendimento localizar(UUID id) {
        Atendimento atendimento = atendimentos.findById(id).orElseThrow(AtendimentoServico::naoEncontrado);
        Escopo escopo = acesso.escopoAtual();
        if (!escopo.irrestrito() && (atendimento.planoId == null
                || !escopo.permite(atendimento.planoId, atendimento.patrocinadorId))) {
            trilha.registrarNegativa("atendimento", id, Map.of("motivo", "fora do escopo"));
            throw naoEncontrado();
        }
        return atendimento;
    }

    private PessoaInscrita pessoaVisivel(UUID id) {
        PessoaInscrita pessoa = pessoas.inscricoes(id)
                .orElseThrow(() -> new NaoEncontradoExcecao("Participante não encontrado."));
        Escopo escopo = acesso.escopoAtual();
        if (!escopo.irrestrito() && pessoa.inscricoes().stream().noneMatch(inscricao ->
                escopo.permite(inscricao.planoId(), inscricao.patrocinadorId()))) {
            trilha.registrarNegativa("participante", id, Map.of("motivo", "fora do escopo"));
            throw new NaoEncontradoExcecao("Participante não encontrado.");
        }
        return pessoa;
    }

    private static void exigirPendente(Atendimento atendimento) {
        if (atendimento.situacao == Situacao.CONCLUIDO) {
            throw new RegraNegocioExcecao("O atendimento está concluído. Reabra-o para continuar.");
        }
    }

    private AtendimentoSaida andamento(Atendimento atendimento, TipoAndamento tipo, String descricao) {
        incluir(atendimento, tipo, descricao.strip());
        return gravar(Acao.ALTERACAO, atendimento, Map.of("andamento", tipo));
    }

    private void incluir(Atendimento atendimento, TipoAndamento tipo, String descricao) {
        AndamentoAtendimento andamento = new AndamentoAtendimento();
        andamento.atendimento = atendimento;
        andamento.ordem = atendimento.andamentos.size() + 1;
        andamento.tipo = tipo;
        andamento.descricao = descricao;
        andamento.autor = acesso.loginAtual();
        andamento.momento = agora();
        atendimento.andamentos.add(andamento);
    }

    private AtendimentoSaida gravar(Acao acao, Atendimento atendimento, Map<String, ?> detalhes) {
        atendimento.atualizadoEm = agora();
        atendimentos.saveAndFlush(atendimento);
        auditar(acao, atendimento, detalhes);
        return saida(atendimento);
    }

    private void auditar(Acao acao, Atendimento atendimento, Map<String, ?> detalhes) {
        trilha.registrar(acao, "atendimento", atendimento.id, titulares(atendimento), detalhes);
    }

    private static List<UUID> titulares(Atendimento atendimento) {
        return List.of(atendimento.pessoaId == null ? atendimento.id : atendimento.pessoaId);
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

    private String nomePlano(Atendimento item) {
        return item.planoId == null ? null : estrutura.nomePlano(item.planoId);
    }

    private boolean atrasado(Atendimento item) {
        return item.situacao != Situacao.CONCLUIDO && item.prazo.isBefore(hoje());
    }

    private AtendimentoResumo resumo(Atendimento item) {
        return new AtendimentoResumo(item.id, item.protocolo, item.pessoaId, item.nome, item.assunto.nome, item.tipo,
                item.situacao, item.resultado, item.responsavel, item.recebidoEm, item.prazo, atrasado(item),
                item.dataConclusao);
    }

    private AtendimentoSaida saida(Atendimento item) {
        LocalDate limite = item.tipo == TipoAtendimento.INFORMACAO
                ? item.prazoDesde.plusDays(TipoAtendimento.LIMITE_INFORMACAO_EM_DIAS) : null;
        return new AtendimentoSaida(item.id, item.protocolo, item.pessoaId, item.nome, item.representante, item.email,
                item.telefone, item.planoId, nomePlano(item),
                item.patrocinadorId == null ? null : estrutura.nomePatrocinador(item.patrocinadorId), item.tipo,
                item.canal, item.assunto.id, item.assunto.nome, item.descricao, item.situacao, item.responsavel,
                item.recebidoEm, item.prazo, limite, atrasado(item), item.resultado, item.resposta,
                item.dataConclusao, item.criadoPor, item.criadoEm, item.versao,
                item.andamentos.stream().map(andamento -> new AndamentoSaida(andamento.tipo, andamento.descricao,
                        andamento.autor, andamento.momento)).toList());
    }

    private static NaoEncontradoExcecao naoEncontrado() {
        return new NaoEncontradoExcecao("Atendimento não encontrado.");
    }
}
