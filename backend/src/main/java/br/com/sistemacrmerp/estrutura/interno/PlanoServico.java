package br.com.sistemacrmerp.estrutura.interno;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.com.sistemacrmerp.acesso.ControleAcesso;
import br.com.sistemacrmerp.acesso.Escopo;
import br.com.sistemacrmerp.auditoria.Acao;
import br.com.sistemacrmerp.auditoria.Diferencas;
import br.com.sistemacrmerp.auditoria.TrilhaAuditoria;
import br.com.sistemacrmerp.comum.ConflitoExcecao;
import br.com.sistemacrmerp.comum.NaoEncontradoExcecao;
import br.com.sistemacrmerp.comum.RegraNegocioExcecao;
import br.com.sistemacrmerp.estrutura.ConsultaEstrutura;
import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.ConvenioEntrada;
import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.ConvenioSaida;
import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.PlanoEntrada;
import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.PlanoResumo;
import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.PlanoSaida;
import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.RegulamentoEntrada;
import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.RegulamentoSaida;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cadastro de planos, com a vigência dos regulamentos e os convênios de adesão.
 */
@Service
@Transactional
class PlanoServico implements ConsultaEstrutura {

    private final PlanoRepositorio planos;
    private final PatrocinadorRepositorio patrocinadores;
    private final ControleAcesso acesso;
    private final TrilhaAuditoria trilha;
    private final Clock relogio;

    PlanoServico(PlanoRepositorio planos, PatrocinadorRepositorio patrocinadores, ControleAcesso acesso,
            TrilhaAuditoria trilha, Clock relogio) {
        this.planos = planos;
        this.patrocinadores = patrocinadores;
        this.acesso = acesso;
        this.trilha = trilha;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public List<PlanoResumo> listar() {
        Escopo escopo = acesso.escopoAtual();
        return planos.findAllByOrderByNome().stream()
                .filter(plano -> visivel(plano, escopo))
                .map(plano -> new PlanoResumo(plano.id, plano.cnpb, plano.nome, plano.modalidade, plano.situacao))
                .toList();
    }

    @Transactional(readOnly = true)
    public PlanoSaida buscar(UUID id) {
        Escopo escopo = acesso.escopoAtual();
        Plano plano = planos.findById(id).filter(item -> visivel(item, escopo))
                .orElseThrow(PlanoServico::planoNaoEncontrado);
        return saida(plano, escopo);
    }

    /** Visível se autorizado diretamente ou por um patrocinador com convênio no plano. */
    private static boolean visivel(Plano plano, Escopo escopo) {
        return escopo.permite(plano.id, null) || plano.convenios.stream()
                .anyMatch(convenio -> escopo.permite(plano.id, convenio.patrocinador.id));
    }

    public PlanoSaida criar(PlanoEntrada dados) {
        return gravar(new Plano(), dados);
    }

    public PlanoSaida alterar(UUID id, PlanoEntrada dados) {
        Plano plano = planos.findById(id).orElseThrow(PlanoServico::planoNaoEncontrado);
        ConflitoExcecao.verificarVersao(plano.versao, dados.versao());
        return gravar(plano, dados);
    }

    private PlanoSaida gravar(Plano plano, PlanoEntrada dados) {
        acesso.exigirAcessoTotal("plano");
        PlanoSaida antes = plano.id == null ? null : saida(plano);
        String cnpb = dados.cnpb().replaceAll("\\D", "");
        planos.findByCnpb(cnpb).filter(outro -> outro != plano).ifPresent(outro -> {
            throw new ConflitoExcecao("Já existe um plano com este CNPB.");
        });
        boolean ativo = dados.situacao() == SituacaoPlano.ATIVO;
        if (ativo && dados.dataFechamento() != null) {
            throw new RegraNegocioExcecao("Um plano ativo não pode ter data de fechamento.");
        }
        if (!ativo && dados.dataFechamento() == null) {
            throw new RegraNegocioExcecao("Informe a data em que o plano foi fechado a novas adesões.");
        }
        if (!ativo && dados.dataFechamento().isBefore(dados.dataInicio())) {
            throw new RegraNegocioExcecao("A data de fechamento não pode ser anterior ao início do plano.");
        }
        boolean vinculoAnterior = plano.regulamentos.stream()
                .anyMatch(regulamento -> regulamento.inicioVigencia.isBefore(dados.dataInicio()))
                || plano.convenios.stream()
                .anyMatch(convenio -> convenio.dataInicio.isBefore(dados.dataInicio()));
        if (vinculoAnterior) {
            throw new RegraNegocioExcecao(
                    "Há regulamento ou convênio de adesão anterior à nova data de início do plano.");
        }
        plano.cnpb = cnpb;
        plano.nome = dados.nome().strip();
        plano.modalidade = dados.modalidade();
        plano.situacao = dados.situacao();
        plano.dataInicio = dados.dataInicio();
        plano.dataFechamento = dados.dataFechamento();
        return gravarEAuditar(plano, antes);
    }

    private PlanoSaida gravarEAuditar(Plano plano, PlanoSaida antes) {
        PlanoSaida depois = saida(planos.saveAndFlush(plano));
        trilha.registrar(antes == null ? Acao.INCLUSAO : Acao.ALTERACAO, "plano", plano.id, List.of(),
                Map.of("campos", Diferencas.valores(antes, depois)));
        return depois;
    }

    public PlanoSaida incluirRegulamento(UUID planoId, RegulamentoEntrada dados) {
        Plano plano = paraAlterarVinculos(planoId);
        PlanoSaida antes = saida(plano);
        Regulamento regulamento = new Regulamento();
        preencher(plano, regulamento, dados);
        plano.regulamentos.add(regulamento);
        return gravarEAuditar(plano, antes);
    }

    public PlanoSaida alterarRegulamento(UUID planoId, UUID id, RegulamentoEntrada dados) {
        Plano plano = paraAlterarVinculos(planoId);
        PlanoSaida antes = saida(plano);
        Regulamento regulamento = plano.regulamentos.stream().filter(item -> item.id.equals(id)).findFirst()
                .orElseThrow(() -> new NaoEncontradoExcecao("Regulamento não encontrado."));
        preencher(plano, regulamento, dados);
        return gravarEAuditar(plano, antes);
    }

    private static void preencher(Plano plano, Regulamento regulamento, RegulamentoEntrada dados) {
        if (dados.inicioVigencia().isBefore(plano.dataInicio)) {
            throw new RegraNegocioExcecao("O regulamento não pode começar antes do início do plano.");
        }
        boolean dataRepetida = plano.regulamentos.stream()
                .anyMatch(outro -> outro != regulamento && outro.inicioVigencia.equals(dados.inicioVigencia()));
        if (dataRepetida) {
            throw new ConflitoExcecao("Já existe um regulamento com início nesta data.");
        }
        regulamento.identificacao = dados.identificacao().strip();
        regulamento.inicioVigencia = dados.inicioVigencia();
    }

    public PlanoSaida incluirConvenio(UUID planoId, ConvenioEntrada dados) {
        Plano plano = paraAlterarVinculos(planoId);
        PlanoSaida antes = saida(plano);
        boolean repetido = plano.convenios.stream()
                .anyMatch(convenio -> convenio.patrocinador.id.equals(dados.patrocinadorId()));
        if (repetido) {
            throw new ConflitoExcecao("Este patrocinador já está vinculado ao plano.");
        }
        ConvenioAdesao convenio = new ConvenioAdesao();
        convenio.patrocinador = patrocinadores.findById(dados.patrocinadorId())
                .orElseThrow(() -> new RegraNegocioExcecao("Patrocinador não encontrado."));
        preencher(plano, convenio, dados);
        plano.convenios.add(convenio);
        return gravarEAuditar(plano, antes);
    }

    /** Altera o período do convênio. O patrocinador não muda; para outro, inclui-se novo convênio. */
    public PlanoSaida alterarConvenio(UUID planoId, UUID id, ConvenioEntrada dados) {
        Plano plano = paraAlterarVinculos(planoId);
        PlanoSaida antes = saida(plano);
        ConvenioAdesao convenio = plano.convenios.stream().filter(item -> item.id.equals(id)).findFirst()
                .orElseThrow(() -> new NaoEncontradoExcecao("Convênio de adesão não encontrado."));
        if (!convenio.patrocinador.id.equals(dados.patrocinadorId())) {
            throw new RegraNegocioExcecao("O patrocinador de um convênio de adesão não pode ser trocado.");
        }
        preencher(plano, convenio, dados);
        return gravarEAuditar(plano, antes);
    }

    private static void preencher(Plano plano, ConvenioAdesao convenio, ConvenioEntrada dados) {
        if (dados.dataInicio().isBefore(plano.dataInicio)) {
            throw new RegraNegocioExcecao("O convênio de adesão não pode começar antes do início do plano.");
        }
        if (dados.dataFim() != null && dados.dataFim().isBefore(dados.dataInicio())) {
            throw new RegraNegocioExcecao("O fim do convênio de adesão não pode ser anterior ao início.");
        }
        convenio.dataInicio = dados.dataInicio();
        convenio.dataFim = dados.dataFim();
    }

    @Override
    @Transactional(readOnly = true)
    public void verificarInscricaoPermitida(UUID planoId, UUID patrocinadorId, LocalDate dataInscricao) {
        Plano plano = planos.findById(planoId)
                .orElseThrow(() -> new RegraNegocioExcecao("Plano não encontrado."));
        ConvenioAdesao convenio = plano.convenios.stream()
                .filter(item -> item.patrocinador.id.equals(patrocinadorId)).findFirst()
                .orElseThrow(() -> new RegraNegocioExcecao("O patrocinador não está vinculado a este plano."));
        if (!convenio.abrange(dataInscricao)) {
            throw new RegraNegocioExcecao("A data de inscrição está fora do período do convênio de adesão.");
        }
        // Inscrições anteriores ao fechamento continuam válidas, inclusive na carga de dados antigos.
        if (plano.dataFechamento != null && dataInscricao.isAfter(plano.dataFechamento)) {
            throw new RegraNegocioExcecao("O plano já estava fechado a novas adesões na data de inscrição.");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public String nomePlano(UUID id) {
        return planos.findById(id).orElseThrow(PlanoServico::planoNaoEncontrado).nome;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean vinculados(UUID planoId, UUID patrocinadorId) {
        return planos.findById(planoId).stream().flatMap(plano -> plano.convenios.stream())
                .anyMatch(convenio -> convenio.patrocinador.id.equals(patrocinadorId));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean beneficioDefinido(UUID planoId) {
        return planos.findById(planoId).orElseThrow(PlanoServico::planoNaoEncontrado).modalidade == Modalidade.BD;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> regulamentoVigente(UUID planoId, LocalDate data) {
        return planos.findById(planoId).orElseThrow(PlanoServico::planoNaoEncontrado).regulamentos.stream()
                .filter(regulamento -> !regulamento.inicioVigencia.isAfter(data))
                .max(Comparator.comparing((Regulamento regulamento) -> regulamento.inicioVigencia))
                .map(regulamento -> regulamento.identificacao);
    }

    @Override
    @Transactional(readOnly = true)
    public String nomePatrocinador(UUID id) {
        return patrocinadores.findById(id)
                .orElseThrow(() -> new NaoEncontradoExcecao("Patrocinador não encontrado.")).razaoSocial;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> planoPorCnpb(String cnpb) {
        return planos.findByCnpb(cnpb.replaceAll("\\D", "")).map(plano -> plano.id);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> patrocinadorPorCnpj(String cnpj) {
        return patrocinadores.findByCnpj(Cnpj.normalizar(cnpj)).map(patrocinador -> patrocinador.id);
    }

    private Plano paraAlterarVinculos(UUID id) {
        acesso.exigirAcessoTotal("plano");
        return planos.buscarParaAlterarVinculos(id).orElseThrow(PlanoServico::planoNaoEncontrado);
    }

    private PlanoSaida saida(Plano plano) {
        return saida(plano, Escopo.TOTAL);
    }

    private PlanoSaida saida(Plano plano, Escopo escopo) {
        List<ConvenioSaida> convenios = plano.convenios.stream()
                .filter(convenio -> escopo.permite(plano.id, convenio.patrocinador.id))
                .sorted(Comparator.comparing((ConvenioAdesao convenio) -> convenio.dataInicio))
                .map(convenio -> new ConvenioSaida(convenio.id, convenio.patrocinador.id,
                        convenio.patrocinador.razaoSocial, convenio.patrocinador.tipo, convenio.dataInicio,
                        convenio.dataFim))
                .toList();
        return new PlanoSaida(plano.id, plano.cnpb, plano.nome, plano.modalidade, plano.situacao,
                plano.dataInicio, plano.dataFechamento, plano.versao, regulamentos(plano), convenios);
    }

    /** Calcula o fim de cada vigência pela véspera do regulamento seguinte. */
    private List<RegulamentoSaida> regulamentos(Plano plano) {
        LocalDate hoje = LocalDate.now(relogio);
        List<Regulamento> ordenados = plano.regulamentos.stream()
                .sorted(Comparator.comparing((Regulamento regulamento) -> regulamento.inicioVigencia)).toList();
        List<RegulamentoSaida> resultado = new ArrayList<>();
        for (int i = 0; i < ordenados.size(); i++) {
            Regulamento atual = ordenados.get(i);
            LocalDate fim = i + 1 < ordenados.size() ? ordenados.get(i + 1).inicioVigencia.minusDays(1) : null;
            boolean vigente = !hoje.isBefore(atual.inicioVigencia) && (fim == null || !hoje.isAfter(fim));
            resultado.add(new RegulamentoSaida(atual.id, atual.identificacao, atual.inicioVigencia, fim, vigente));
        }
        return resultado;
    }

    private static NaoEncontradoExcecao planoNaoEncontrado() {
        return new NaoEncontradoExcecao("Plano não encontrado.");
    }
}
