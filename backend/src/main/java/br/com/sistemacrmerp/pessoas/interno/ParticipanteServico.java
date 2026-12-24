package br.com.sistemacrmerp.pessoas.interno;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.com.sistemacrmerp.acesso.ControleAcesso;
import br.com.sistemacrmerp.acesso.Escopo;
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
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.DadosBancariosEntrada;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.DadosBancariosSaida;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.InscricaoEntrada;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.InscricaoSaida;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.ParticipanteAlteracao;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.ParticipanteEntrada;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.ParticipanteResumo;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.ParticipanteSaida;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.PesquisaEntrada;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cadastro básico de participantes e das inscrições em planos. Toda consulta e toda alteração
 * ficam registradas na trilha de auditoria.
 */
@Service
@Transactional
class ParticipanteServico {

    static final int TAMANHO_PAGINA = 20;

    private final PessoaRepositorio pessoas;
    private final ConsultaEstrutura estrutura;
    private final ControleAcesso acesso;
    private final TrilhaAuditoria trilha;
    private final Cifrador cifrador;

    ParticipanteServico(PessoaRepositorio pessoas, ConsultaEstrutura estrutura, ControleAcesso acesso,
            TrilhaAuditoria trilha, Cifrador cifrador) {
        this.pessoas = pessoas;
        this.estrutura = estrutura;
        this.acesso = acesso;
        this.trilha = trilha;
        this.cifrador = cifrador;
    }

    public Pagina<ParticipanteResumo> pesquisar(PesquisaEntrada pesquisa) {
        String texto = pesquisa.texto() == null ? "" : pesquisa.texto().strip();
        boolean porCpf = Cpf.normalizar(texto).matches("[0-9]{11}");
        int numero = pesquisa.pagina() == null ? 0 : pesquisa.pagina();
        Escopo escopo = acesso.escopoAtual();
        Page<Pessoa> pagina = pessoas.findAll(
                (porCpf ? FiltroPessoas.porCpf(indice(Cpf.normalizar(texto))) : FiltroPessoas.porNome(texto))
                        .and(FiltroPessoas.comInscricao(pesquisa.planoId(), escopo)),
                PageRequest.of(numero, TAMANHO_PAGINA, Sort.by("nome", "id")));
        List<ParticipanteResumo> itens = pagina.stream()
                .map(pessoa -> new ParticipanteResumo(pessoa.id, Cpf.mascarar(pessoa.cpf), pessoa.nome,
                        visiveis(pessoa, escopo).size()))
                .toList();
        trilha.registrar(Acao.CONSULTA, "participante", null, itens.stream().map(ParticipanteResumo::id).toList(),
                Map.of("pesquisa", porCpf ? "cpf" : texto.isEmpty() ? "todos" : "nome", "pagina", numero,
                        "total", pagina.getTotalElements()));
        return new Pagina<>(itens, numero, TAMANHO_PAGINA, pagina.getTotalElements());
    }

    public ParticipanteSaida buscar(UUID id) {
        Pessoa pessoa = noEscopo(pessoas.findById(id), id);
        auditar(Acao.CONSULTA, pessoa, Map.of());
        return saida(pessoa);
    }

    /**
     * Cadastra uma pessoa ainda sem inscrição. Quem tem acesso restrito não pode fazê-lo, pois a
     * pessoa ficaria fora do seu escopo.
     */
    public ParticipanteSaida criar(ParticipanteEntrada dados) {
        acesso.exigirAcessoTotal("participante");
        String cpf = Cpf.normalizar(dados.cpf());
        if (pessoas.existsByCpfIndice(indice(cpf))) {
            throw new ConflitoExcecao(
                    "Já existe uma pessoa com este CPF. Pesquise pelo CPF e inclua a nova inscrição no cadastro dela.");
        }
        Pessoa pessoa = new Pessoa();
        pessoa.cpf = cpf;
        pessoa.cpfIndice = indice(cpf);
        pessoa.nome = dados.nome().strip();
        pessoa.dataNascimento = dados.dataNascimento();
        pessoa.email = vazioParaNulo(dados.email());
        pessoa.telefone = vazioParaNulo(dados.telefone());
        pessoas.saveAndFlush(pessoa);
        auditar(Acao.INCLUSAO, pessoa, Map.of());
        return saida(pessoa);
    }

    public ParticipanteSaida alterar(UUID id, ParticipanteAlteracao dados) {
        Pessoa pessoa = noEscopo(pessoas.findById(id), id);
        ConflitoExcecao.verificarVersao(pessoa.versao, dados.versao());
        ParticipanteSaida antes = saida(pessoa);
        pessoa.nome = dados.nome().strip();
        pessoa.dataNascimento = dados.dataNascimento();
        pessoa.email = vazioParaNulo(dados.email());
        pessoa.telefone = vazioParaNulo(dados.telefone());
        ParticipanteSaida depois = saida(pessoas.saveAndFlush(pessoa));
        auditar(Acao.ALTERACAO, pessoa, Map.of("campos", Diferencas.campos(antes, depois)));
        return depois;
    }

    public ParticipanteSaida alterarDadosBancarios(UUID id, DadosBancariosEntrada dados) {
        Pessoa pessoa = noEscopo(pessoas.findById(id), id);
        ConflitoExcecao.verificarVersao(pessoa.versao, dados.versao());
        pessoa.banco = dados.banco();
        pessoa.agencia = dados.agencia().toUpperCase(Locale.ROOT);
        pessoa.conta = dados.conta().toUpperCase(Locale.ROOT);
        pessoas.saveAndFlush(pessoa);
        auditar(Acao.ALTERACAO, pessoa, Map.of("campos", List.of("dadosBancarios")));
        return saida(pessoa);
    }

    public ParticipanteSaida incluirInscricao(UUID pessoaId, InscricaoEntrada dados) {
        Pessoa pessoa = paraAlterarInscricoes(pessoaId);
        acesso.exigirPermissao(dados.planoId(), dados.patrocinadorId(), "inscricao");
        boolean repetida = pessoa.inscricoes.stream()
                .anyMatch(inscricao -> inscricao.planoId.equals(dados.planoId())
                        && inscricao.patrocinadorId.equals(dados.patrocinadorId()));
        if (repetida) {
            throw new ConflitoExcecao("A pessoa já está inscrita neste plano por este patrocinador.");
        }
        Inscricao inscricao = new Inscricao();
        inscricao.planoId = dados.planoId();
        inscricao.patrocinadorId = dados.patrocinadorId();
        preencher(inscricao, dados);
        pessoa.inscricoes.add(inscricao);
        return gravarInscricao(Acao.INCLUSAO, pessoa, inscricao);
    }

    public ParticipanteSaida alterarInscricao(UUID pessoaId, UUID id, InscricaoEntrada dados) {
        Pessoa pessoa = paraAlterarInscricoes(pessoaId);
        Inscricao inscricao = visiveis(pessoa, acesso.escopoAtual()).stream().filter(item -> item.id.equals(id)).findFirst()
                .orElseThrow(() -> new NaoEncontradoExcecao("Inscrição não encontrada."));
        if (!inscricao.planoId.equals(dados.planoId())
                || !inscricao.patrocinadorId.equals(dados.patrocinadorId())) {
            throw new RegraNegocioExcecao("O plano e o patrocinador de uma inscrição não podem ser trocados.");
        }
        preencher(inscricao, dados);
        return gravarInscricao(Acao.ALTERACAO, pessoa, inscricao);
    }

    private ParticipanteSaida gravarInscricao(Acao acao, Pessoa pessoa, Inscricao inscricao) {
        pessoas.saveAndFlush(pessoa);
        trilha.registrar(acao, "inscricao", inscricao.id, List.of(pessoa.id),
                Map.of("planoId", inscricao.planoId, "patrocinadorId", inscricao.patrocinadorId));
        return saida(pessoa);
    }

    private void auditar(Acao acao, Pessoa pessoa, Map<String, ?> detalhes) {
        trilha.registrar(acao, "participante", pessoa.id, List.of(pessoa.id), detalhes);
    }

    /** Aplica à inscrição os dados informados, depois de conferir as regras do plano e a matrícula. */
    public void preencher(Inscricao inscricao, InscricaoEntrada dados) {
        if (!dados.dataInscricao().equals(inscricao.dataInscricao)) {
            estrutura.verificarInscricaoPermitida(dados.planoId(), dados.patrocinadorId(), dados.dataInscricao());
        }
        String matricula = dados.matricula().strip();
        if (pessoas.matriculaEmUso(dados.planoId(), dados.patrocinadorId(), matricula, inscricao.id)) {
            throw new ConflitoExcecao("Esta matrícula já está em uso neste plano e patrocinador.");
        }
        inscricao.matricula = matricula;
        inscricao.situacao = dados.situacao();
        inscricao.dataInscricao = dados.dataInscricao();
    }

    private Pessoa paraAlterarInscricoes(UUID id) {
        return noEscopo(pessoas.buscarParaAlterarInscricoes(id), id);
    }

    /**
     * Devolve a pessoa se ela tiver ao menos uma inscrição que o usuário possa ver. Fora do escopo,
     * a resposta é igual à de uma pessoa inexistente, mas a tentativa fica registrada.
     */
    private Pessoa noEscopo(Optional<Pessoa> encontrada, UUID id) {
        Pessoa pessoa = encontrada.orElseThrow(ParticipanteServico::naoEncontrado);
        Escopo escopo = acesso.escopoAtual();
        if (!escopo.irrestrito() && visiveis(pessoa, escopo).isEmpty()) {
            trilha.registrarNegativa("participante", id, Map.of("motivo", "fora do escopo"));
            throw naoEncontrado();
        }
        return pessoa;
    }

    private static List<Inscricao> visiveis(Pessoa pessoa, Escopo escopo) {
        return pessoa.inscricoes.stream()
                .filter(inscricao -> escopo.permite(inscricao.planoId, inscricao.patrocinadorId)).toList();
    }

    private static String vazioParaNulo(String valor) {
        return valor == null || valor.isBlank() ? null : valor.strip();
    }

    private ParticipanteSaida saida(Pessoa pessoa) {
        List<InscricaoSaida> inscricoes = visiveis(pessoa, acesso.escopoAtual()).stream()
                .sorted(Comparator.comparing((Inscricao inscricao) -> inscricao.dataInscricao))
                .map(inscricao -> new InscricaoSaida(inscricao.id, inscricao.planoId, inscricao.patrocinadorId,
                        inscricao.matricula, inscricao.situacao, inscricao.dataInscricao))
                .toList();
        return new ParticipanteSaida(pessoa.id, Cpf.mascarar(pessoa.cpf), pessoa.nome, pessoa.dataNascimento,
                pessoa.email, pessoa.telefone, dadosBancarios(pessoa), pessoa.versao, inscricoes);
    }

    /** O RH do patrocinador não recebe dados bancários, que são usados só pelo fundo. */
    private DadosBancariosSaida dadosBancarios(Pessoa pessoa) {
        if (pessoa.banco == null || !acesso.possuiPerfil("administrador", "gestor", "atendente", "encarregado")) {
            return null;
        }
        return new DadosBancariosSaida(pessoa.banco, mascararFim(pessoa.agencia), mascararFim(pessoa.conta));
    }

    /** Mantém visíveis apenas os dois últimos caracteres. */
    private static String mascararFim(String valor) {
        int visiveis = Math.min(2, valor.length() - 1);
        return "*".repeat(valor.length() - visiveis) + valor.substring(valor.length() - visiveis);
    }

    private String indice(String cpf) {
        return cifrador.indice(ColunasCifradas.CPF, cpf);
    }

    private static NaoEncontradoExcecao naoEncontrado() {
        return new NaoEncontradoExcecao("Participante não encontrado.");
    }
}
