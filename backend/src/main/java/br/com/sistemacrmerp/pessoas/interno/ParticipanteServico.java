package br.com.sistemacrmerp.pessoas.interno;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import br.com.sistemacrmerp.auditoria.Acao;
import br.com.sistemacrmerp.auditoria.Diferencas;
import br.com.sistemacrmerp.auditoria.TrilhaAuditoria;
import br.com.sistemacrmerp.comum.ConflitoExcecao;
import br.com.sistemacrmerp.comum.NaoEncontradoExcecao;
import br.com.sistemacrmerp.comum.Pagina;
import br.com.sistemacrmerp.comum.RegraNegocioExcecao;
import br.com.sistemacrmerp.estrutura.ConsultaEstrutura;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.InscricaoEntrada;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.InscricaoSaida;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.ParticipanteAlteracao;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.ParticipanteEntrada;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.ParticipanteResumo;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.ParticipanteSaida;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.PesquisaEntrada;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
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
    private final TrilhaAuditoria trilha;

    ParticipanteServico(PessoaRepositorio pessoas, ConsultaEstrutura estrutura, TrilhaAuditoria trilha) {
        this.pessoas = pessoas;
        this.estrutura = estrutura;
        this.trilha = trilha;
    }

    public Pagina<ParticipanteResumo> pesquisar(PesquisaEntrada pesquisa) {
        String texto = pesquisa.texto() == null ? "" : pesquisa.texto().strip();
        boolean porCpf = Cpf.normalizar(texto).matches("[0-9]{11}");
        int numero = pesquisa.pagina() == null ? 0 : pesquisa.pagina();
        String nome = porCpf ? "%" : "%" + escapar(texto.toLowerCase(Locale.ROOT)) + "%";
        Page<Pessoa> pagina = pessoas.pesquisar(porCpf ? Cpf.normalizar(texto) : null, nome,
                pesquisa.planoId(), PageRequest.of(numero, TAMANHO_PAGINA));
        List<ParticipanteResumo> itens = pagina.stream()
                .map(pessoa -> new ParticipanteResumo(pessoa.id, Cpf.mascarar(pessoa.cpf), pessoa.nome,
                        pessoa.inscricoes.size()))
                .toList();
        trilha.registrar(Acao.CONSULTA, "participante", null, itens.stream().map(ParticipanteResumo::id).toList(),
                Map.of("pesquisa", porCpf ? "cpf" : texto.isEmpty() ? "todos" : "nome", "pagina", numero,
                        "total", pagina.getTotalElements()));
        return new Pagina<>(itens, numero, TAMANHO_PAGINA, pagina.getTotalElements());
    }

    /** Faz os curingas do SQL serem pesquisados como texto comum. */
    private static String escapar(String texto) {
        return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    public ParticipanteSaida buscar(UUID id) {
        Pessoa pessoa = pessoas.findById(id).orElseThrow(ParticipanteServico::naoEncontrado);
        auditar(Acao.CONSULTA, pessoa, Map.of());
        return saida(pessoa);
    }

    public ParticipanteSaida criar(ParticipanteEntrada dados) {
        String cpf = Cpf.normalizar(dados.cpf());
        if (pessoas.existsByCpf(cpf)) {
            throw new ConflitoExcecao(
                    "Já existe uma pessoa com este CPF. Pesquise pelo CPF e inclua a nova inscrição no cadastro dela.");
        }
        Pessoa pessoa = new Pessoa();
        pessoa.cpf = cpf;
        pessoa.nome = dados.nome().strip();
        pessoa.dataNascimento = dados.dataNascimento();
        pessoa.email = vazioParaNulo(dados.email());
        pessoa.telefone = vazioParaNulo(dados.telefone());
        pessoas.saveAndFlush(pessoa);
        auditar(Acao.INCLUSAO, pessoa, Map.of());
        return saida(pessoa);
    }

    public ParticipanteSaida alterar(UUID id, ParticipanteAlteracao dados) {
        Pessoa pessoa = pessoas.findById(id).orElseThrow(ParticipanteServico::naoEncontrado);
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

    public ParticipanteSaida incluirInscricao(UUID pessoaId, InscricaoEntrada dados) {
        Pessoa pessoa = paraAlterarInscricoes(pessoaId);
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
        Inscricao inscricao = pessoa.inscricoes.stream().filter(item -> item.id.equals(id)).findFirst()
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

    private void preencher(Inscricao inscricao, InscricaoEntrada dados) {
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
        return pessoas.buscarParaAlterarInscricoes(id).orElseThrow(ParticipanteServico::naoEncontrado);
    }

    private static String vazioParaNulo(String valor) {
        return valor == null || valor.isBlank() ? null : valor.strip();
    }

    private static ParticipanteSaida saida(Pessoa pessoa) {
        List<InscricaoSaida> inscricoes = pessoa.inscricoes.stream()
                .sorted(Comparator.comparing((Inscricao inscricao) -> inscricao.dataInscricao))
                .map(inscricao -> new InscricaoSaida(inscricao.id, inscricao.planoId, inscricao.patrocinadorId,
                        inscricao.matricula, inscricao.situacao, inscricao.dataInscricao))
                .toList();
        return new ParticipanteSaida(pessoa.id, Cpf.mascarar(pessoa.cpf), pessoa.nome, pessoa.dataNascimento,
                pessoa.email, pessoa.telefone, pessoa.versao, inscricoes);
    }

    private static NaoEncontradoExcecao naoEncontrado() {
        return new NaoEncontradoExcecao("Participante não encontrado.");
    }
}
