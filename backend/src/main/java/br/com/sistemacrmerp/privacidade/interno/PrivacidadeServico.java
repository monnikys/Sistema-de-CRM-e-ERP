package br.com.sistemacrmerp.privacidade.interno;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import br.com.sistemacrmerp.adesao.ConsultaAdesao;
import br.com.sistemacrmerp.atendimento.ConsultaAtendimento;
import br.com.sistemacrmerp.auditoria.Acao;
import br.com.sistemacrmerp.auditoria.Diferencas;
import br.com.sistemacrmerp.auditoria.TrilhaAuditoria;
import br.com.sistemacrmerp.cobranca.ConsultaCobranca;
import br.com.sistemacrmerp.comum.ConflitoExcecao;
import br.com.sistemacrmerp.comum.NaoEncontradoExcecao;
import br.com.sistemacrmerp.comum.Pagina;
import br.com.sistemacrmerp.comum.RegraNegocioExcecao;
import br.com.sistemacrmerp.pessoas.ConsultaPessoas;
import br.com.sistemacrmerp.pessoas.ConsultaPessoas.DadosTitular;
import br.com.sistemacrmerp.privacidade.interno.PrivacidadeDados.PedidoAndamento;
import br.com.sistemacrmerp.privacidade.interno.PrivacidadeDados.PedidoEntrada;
import br.com.sistemacrmerp.privacidade.interno.PrivacidadeDados.PedidoSaida;
import br.com.sistemacrmerp.privacidade.interno.PrivacidadeDados.RelatorioTitular;
import br.com.sistemacrmerp.privacidade.interno.PrivacidadeDados.TratamentoEntrada;
import br.com.sistemacrmerp.privacidade.interno.PrivacidadeDados.TratamentoSaida;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Inventário de tratamentos, pedidos de titulares e relatório do titular.
 */
@Service
@Transactional
class PrivacidadeServico {

    /** Prazo da declaração completa, contado do requerimento (art. 19, II, da LGPD). */
    static final int PRAZO_EM_DIAS = 15;
    static final int TAMANHO_PAGINA = 20;

    private final TratamentoRepositorio tratamentos;
    private final PedidoRepositorio pedidos;
    private final ConsultaPessoas pessoas;
    private final ConsultaAdesao adesoes;
    private final ConsultaAtendimento atendimentos;
    private final ConsultaCobranca cobrancas;
    private final TrilhaAuditoria trilha;
    private final Clock relogio;

    PrivacidadeServico(TratamentoRepositorio tratamentos, PedidoRepositorio pedidos, ConsultaPessoas pessoas,
            ConsultaAdesao adesoes, ConsultaAtendimento atendimentos, ConsultaCobranca cobrancas,
            TrilhaAuditoria trilha, Clock relogio) {
        this.tratamentos = tratamentos;
        this.pedidos = pedidos;
        this.pessoas = pessoas;
        this.adesoes = adesoes;
        this.atendimentos = atendimentos;
        this.cobrancas = cobrancas;
        this.trilha = trilha;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public List<TratamentoSaida> listarTratamentos() {
        return tratamentos.findAllByOrderByFinalidade().stream().map(PrivacidadeServico::saida).toList();
    }

    public TratamentoSaida criarTratamento(TratamentoEntrada dados) {
        return gravar(new TratamentoDados(), dados, null);
    }

    public TratamentoSaida alterarTratamento(UUID id, TratamentoEntrada dados) {
        TratamentoDados tratamento = tratamentos.findById(id)
                .orElseThrow(() -> new NaoEncontradoExcecao("Tratamento não encontrado."));
        ConflitoExcecao.verificarVersao(tratamento.versao, dados.versao());
        return gravar(tratamento, dados, saida(tratamento));
    }

    private TratamentoSaida gravar(TratamentoDados tratamento, TratamentoEntrada dados, TratamentoSaida antes) {
        tratamento.finalidade = dados.finalidade().strip();
        tratamento.dados = dados.dados().strip();
        tratamento.origem = dados.origem().strip();
        tratamento.baseLegal = dados.baseLegal();
        tratamento.compartilhamento = dados.compartilhamento() == null || dados.compartilhamento().isBlank()
                ? null : dados.compartilhamento().strip();
        tratamento.prazoGuarda = dados.prazoGuarda().strip();
        TratamentoSaida depois = saida(tratamentos.saveAndFlush(tratamento));
        trilha.registrar(antes == null ? Acao.INCLUSAO : Acao.ALTERACAO, "tratamento", tratamento.id, List.of(),
                Map.of("campos", Diferencas.valores(antes, depois)));
        return depois;
    }

    /** A lista mostra o nome dos titulares; por isso, a consulta é auditada. */
    public Pagina<PedidoSaida> listarPedidos(int numero) {
        Page<PedidoTitular> pagina = pedidos.listar(PageRequest.of(numero, TAMANHO_PAGINA));
        Map<UUID, String> nomes = pessoas.nomes(
                pagina.stream().map(pedido -> pedido.pessoaId).collect(Collectors.toSet()));
        trilha.registrar(Acao.CONSULTA, "pedido-titular", null, nomes.keySet(), Map.of("pagina", numero));
        return new Pagina<>(pagina.stream().map(pedido -> saida(pedido, nomes.get(pedido.pessoaId))).toList(),
                numero, TAMANHO_PAGINA, pagina.getTotalElements());
    }

    public PedidoSaida abrirPedido(PedidoEntrada dados) {
        String nome = pessoas.nomes(Set.of(dados.pessoaId())).get(dados.pessoaId());
        if (nome == null) {
            throw new RegraNegocioExcecao("Participante não encontrado.");
        }
        PedidoTitular pedido = new PedidoTitular();
        pedido.numero = pedidos.proximoNumero();
        pedido.pessoaId = dados.pessoaId();
        pedido.tipo = dados.tipo();
        pedido.situacao = SituacaoPedido.ABERTO;
        pedido.descricao = dados.descricao().strip();
        pedido.dataPedido = dados.dataPedido();
        pedido.prazo = dados.dataPedido().plusDays(PRAZO_EM_DIAS);
        return gravar(Acao.INCLUSAO, pedido, nome);
    }

    public PedidoSaida andamento(UUID id, PedidoAndamento dados) {
        PedidoTitular pedido = pedidos.findById(id)
                .orElseThrow(() -> new NaoEncontradoExcecao("Pedido não encontrado."));
        ConflitoExcecao.verificarVersao(pedido.versao, dados.versao());
        if (pedido.situacao.concluido()) {
            throw new RegraNegocioExcecao("Um pedido concluído não pode ser alterado. Registre um novo pedido.");
        }
        boolean semResposta = dados.resposta() == null || dados.resposta().isBlank();
        if (dados.situacao().concluido() && semResposta) {
            throw new RegraNegocioExcecao("Informe a resposta dada ao titular para concluir o pedido.");
        }
        pedido.situacao = dados.situacao();
        pedido.resposta = semResposta ? null : dados.resposta().strip();
        pedido.dataConclusao = dados.situacao().concluido() ? LocalDate.now(relogio) : null;
        return gravar(Acao.ALTERACAO, pedido, pessoas.nomes(Set.of(pedido.pessoaId)).get(pedido.pessoaId));
    }

    private PedidoSaida gravar(Acao acao, PedidoTitular pedido, String nome) {
        pedidos.saveAndFlush(pedido);
        trilha.registrar(acao, "pedido-titular", pedido.id, List.of(pedido.pessoaId),
                Map.of("numero", pedido.numero, "tipo", pedido.tipo, "situacao", pedido.situacao));
        return saida(pedido, nome);
    }

    /** Gera o relatório com CPF e dados bancários completos; cada emissão fica registrada. */
    public RelatorioTitular relatorio(UUID pessoaId) {
        DadosTitular titular = pessoas.buscarTitular(pessoaId);
        trilha.registrar(Acao.CONSULTA, "relatorio-titular", pessoaId, List.of(pessoaId),
                Map.of("dadosCompletos", true));
        return new RelatorioTitular(relogio.instant(), titular, adesoes.porCpf(titular.cpf()),
                atendimentos.porPessoa(pessoaId), cobrancas.porPessoa(pessoaId), listarTratamentos());
    }

    private static TratamentoSaida saida(TratamentoDados item) {
        return new TratamentoSaida(item.id, item.finalidade, item.dados, item.origem, item.baseLegal,
                item.compartilhamento, item.prazoGuarda, item.versao);
    }

    private PedidoSaida saida(PedidoTitular pedido, String nome) {
        boolean atrasado = !pedido.situacao.concluido() && LocalDate.now(relogio).isAfter(pedido.prazo);
        return new PedidoSaida(pedido.id, pedido.numero, pedido.pessoaId, nome, pedido.tipo, pedido.situacao,
                pedido.descricao, pedido.dataPedido, pedido.prazo, atrasado, pedido.dataConclusao, pedido.resposta,
                pedido.versao);
    }
}
