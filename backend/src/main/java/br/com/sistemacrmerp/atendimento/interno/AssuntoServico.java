package br.com.sistemacrmerp.atendimento.interno;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.com.sistemacrmerp.acesso.ControleAcesso;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.AssuntoEntrada;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.AssuntoSaida;
import br.com.sistemacrmerp.auditoria.Acao;
import br.com.sistemacrmerp.auditoria.Diferencas;
import br.com.sistemacrmerp.auditoria.TrilhaAuditoria;
import br.com.sistemacrmerp.comum.ConflitoExcecao;
import br.com.sistemacrmerp.comum.NaoEncontradoExcecao;
import br.com.sistemacrmerp.comum.RegraNegocioExcecao;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Assuntos de atendimento e seus prazos, que valem para o fundo todo.
 */
@Service
@Transactional
class AssuntoServico {

    private final AssuntoRepositorio assuntos;
    private final ControleAcesso acesso;
    private final TrilhaAuditoria trilha;

    AssuntoServico(AssuntoRepositorio assuntos, ControleAcesso acesso, TrilhaAuditoria trilha) {
        this.assuntos = assuntos;
        this.acesso = acesso;
        this.trilha = trilha;
    }

    @Transactional(readOnly = true)
    public List<AssuntoSaida> listar() {
        return assuntos.findAllByOrderByNome().stream().map(AssuntoServico::saida).toList();
    }

    public AssuntoSaida criar(AssuntoEntrada dados) {
        return gravar(new AssuntoAtendimento(), dados, null);
    }

    /** O novo prazo vale para os próximos registros; os atendimentos existentes mantêm o seu. */
    public AssuntoSaida alterar(UUID id, AssuntoEntrada dados) {
        AssuntoAtendimento assunto = assuntos.findById(id)
                .orElseThrow(() -> new NaoEncontradoExcecao("Assunto não encontrado."));
        ConflitoExcecao.verificarVersao(assunto.versao, dados.versao());
        return gravar(assunto, dados, saida(assunto));
    }

    private AssuntoSaida gravar(AssuntoAtendimento assunto, AssuntoEntrada dados, AssuntoSaida antes) {
        acesso.exigirAcessoTotal("assunto-atendimento");
        String nome = dados.nome().strip();
        assuntos.findByNomeIgnoreCase(nome).filter(outro -> !outro.id.equals(assunto.id)).ifPresent(outro -> {
            throw new ConflitoExcecao("Já existe um assunto com este nome.");
        });
        assunto.nome = nome;
        assunto.prazoDias = dados.prazoDias();
        assunto.ativo = dados.ativo();
        AssuntoSaida depois = saida(assuntos.saveAndFlush(assunto));
        trilha.registrar(antes == null ? Acao.INCLUSAO : Acao.ALTERACAO, "assunto-atendimento", assunto.id,
                List.of(), Map.of("campos", Diferencas.valores(antes, depois)));
        return depois;
    }

    /** Assunto que pode ser usado em um novo registro. */
    AssuntoAtendimento ativo(UUID id) {
        return assuntos.findById(id).filter(assunto -> assunto.ativo)
                .orElseThrow(() -> new RegraNegocioExcecao("Escolha um assunto ativo."));
    }

    private static AssuntoSaida saida(AssuntoAtendimento item) {
        return new AssuntoSaida(item.id, item.nome, item.prazoDias, item.ativo, item.versao);
    }
}
