package br.com.sistemacrmerp.estrutura.interno;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.com.sistemacrmerp.acesso.ControleAcesso;
import br.com.sistemacrmerp.acesso.Escopo;
import br.com.sistemacrmerp.auditoria.Acao;
import br.com.sistemacrmerp.auditoria.Diferencas;
import br.com.sistemacrmerp.auditoria.TrilhaAuditoria;
import br.com.sistemacrmerp.comum.ConflitoExcecao;
import br.com.sistemacrmerp.comum.NaoEncontradoExcecao;
import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.EntidadeEntrada;
import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.EntidadeSaida;
import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.PatrocinadorEntrada;
import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.PatrocinadorSaida;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cadastros da entidade e dos patrocinadores.
 */
@Service
@Transactional
class CadastroServico {

    private final EntidadeRepositorio entidades;
    private final PatrocinadorRepositorio patrocinadores;
    private final PlanoRepositorio planos;
    private final ControleAcesso acesso;
    private final TrilhaAuditoria trilha;

    CadastroServico(EntidadeRepositorio entidades, PatrocinadorRepositorio patrocinadores,
            PlanoRepositorio planos, ControleAcesso acesso, TrilhaAuditoria trilha) {
        this.entidades = entidades;
        this.patrocinadores = patrocinadores;
        this.planos = planos;
        this.acesso = acesso;
        this.trilha = trilha;
    }

    @Transactional(readOnly = true)
    public EntidadeSaida buscarEntidade() {
        return entidades.buscarUnica().map(CadastroServico::saida)
                .orElseThrow(() -> new NaoEncontradoExcecao("A entidade ainda não foi cadastrada."));
    }

    /** Cadastra a entidade no primeiro uso do ambiente e a altera nos seguintes. */
    public EntidadeSaida salvarEntidade(EntidadeEntrada dados) {
        Entidade entidade = entidades.buscarUnica().orElseGet(Entidade::new);
        EntidadeSaida antes = entidade.id == null ? null : saida(entidade);
        if (antes != null) {
            ConflitoExcecao.verificarVersao(entidade.versao, dados.versao());
        }
        entidade.cnpj = Cnpj.normalizar(dados.cnpj());
        entidade.razaoSocial = dados.razaoSocial().strip();
        entidade.sigla = dados.sigla().strip();
        entidade.codigoPrevic = dados.codigoPrevic() == null || dados.codigoPrevic().isBlank()
                ? null : dados.codigoPrevic().strip();
        EntidadeSaida depois = saida(entidades.saveAndFlush(entidade));
        auditar("entidade", entidade.id, antes, depois);
        return depois;
    }

    @Transactional(readOnly = true)
    public List<PatrocinadorSaida> listarPatrocinadores() {
        Escopo escopo = acesso.escopoAtual();
        return patrocinadores.findAllByOrderByRazaoSocial().stream()
                .filter(patrocinador -> escopo.irrestrito() || visivel(patrocinador, escopo))
                .map(CadastroServico::saida).toList();
    }

    /** Visível se autorizado diretamente ou por um plano em que tem convênio. */
    private boolean visivel(Patrocinador patrocinador, Escopo escopo) {
        return escopo.permite(null, patrocinador.id) || planos.findAllByOrderByNome().stream()
                .anyMatch(plano -> escopo.permite(plano.id, patrocinador.id) && plano.convenios.stream()
                        .anyMatch(convenio -> convenio.patrocinador.id.equals(patrocinador.id)));
    }

    public PatrocinadorSaida criarPatrocinador(PatrocinadorEntrada dados) {
        return gravar(new Patrocinador(), dados);
    }

    public PatrocinadorSaida alterarPatrocinador(UUID id, PatrocinadorEntrada dados) {
        Patrocinador patrocinador = patrocinadores.findById(id)
                .orElseThrow(() -> new NaoEncontradoExcecao("Patrocinador não encontrado."));
        ConflitoExcecao.verificarVersao(patrocinador.versao, dados.versao());
        return gravar(patrocinador, dados);
    }

    private PatrocinadorSaida gravar(Patrocinador patrocinador, PatrocinadorEntrada dados) {
        acesso.exigirAcessoTotal("patrocinador");
        PatrocinadorSaida antes = patrocinador.id == null ? null : saida(patrocinador);
        String cnpj = Cnpj.normalizar(dados.cnpj());
        patrocinadores.findByCnpj(cnpj).filter(outro -> outro != patrocinador).ifPresent(outro -> {
            throw new ConflitoExcecao("Já existe um patrocinador com este CNPJ.");
        });
        patrocinador.cnpj = cnpj;
        patrocinador.razaoSocial = dados.razaoSocial().strip();
        patrocinador.tipo = dados.tipo();
        PatrocinadorSaida depois = saida(patrocinadores.saveAndFlush(patrocinador));
        auditar("patrocinador", patrocinador.id, antes, depois);
        return depois;
    }

    private void auditar(String recurso, UUID id, Object antes, Object depois) {
        trilha.registrar(antes == null ? Acao.INCLUSAO : Acao.ALTERACAO, recurso, id, List.of(),
                Map.of("campos", Diferencas.valores(antes, depois)));
    }

    private static EntidadeSaida saida(Entidade entidade) {
        return new EntidadeSaida(entidade.cnpj, entidade.razaoSocial, entidade.sigla, entidade.codigoPrevic,
                entidade.versao);
    }

    private static PatrocinadorSaida saida(Patrocinador patrocinador) {
        return new PatrocinadorSaida(patrocinador.id, patrocinador.cnpj, patrocinador.razaoSocial,
                patrocinador.tipo, patrocinador.versao);
    }
}
