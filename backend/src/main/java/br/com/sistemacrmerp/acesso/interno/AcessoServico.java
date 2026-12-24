package br.com.sistemacrmerp.acesso.interno;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import br.com.sistemacrmerp.acesso.AcessoNegadoExcecao;
import br.com.sistemacrmerp.acesso.ControleAcesso;
import br.com.sistemacrmerp.acesso.Escopo;
import br.com.sistemacrmerp.acesso.Escopo.Autorizacao;
import br.com.sistemacrmerp.auditoria.Acao;
import br.com.sistemacrmerp.auditoria.TrilhaAuditoria;
import br.com.sistemacrmerp.comum.ConflitoExcecao;
import br.com.sistemacrmerp.comum.NaoEncontradoExcecao;
import br.com.sistemacrmerp.comum.RegraNegocioExcecao;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Calcula o escopo do usuário atual e mantém as autorizações por plano e patrocinador.
 *
 * <p>Regras do escopo:
 * <ul>
 *   <li>administrador e encarregado veem todo o fundo;</li>
 *   <li>quem tem autorizações cadastradas vê apenas o que elas permitem;</li>
 *   <li>o RH de um patrocinador sem autorização cadastrada não vê nada;</li>
 *   <li>a equipe interna (gestor e atendente) sem autorização cadastrada vê todo o fundo.</li>
 * </ul>
 */
@Service
@Transactional
class AcessoServico implements ControleAcesso {

    private final AutorizacaoRepositorio autorizacoes;
    private final TrilhaAuditoria trilha;

    AcessoServico(AutorizacaoRepositorio autorizacoes, TrilhaAuditoria trilha) {
        this.autorizacoes = autorizacoes;
        this.trilha = trilha;
    }

    @Override
    public Escopo escopoAtual() {
        if (possuiPerfil("administrador", "encarregado")) {
            return Escopo.TOTAL;
        }
        List<Autorizacao> permitidas = autorizacoes.findByLogin(loginAtual()).stream()
                .map(item -> new Autorizacao(item.planoId, item.patrocinadorId)).toList();
        if (permitidas.isEmpty() && !possuiPerfil("rh-patrocinador")) {
            return Escopo.TOTAL;
        }
        return new Escopo(false, permitidas);
    }

    @Override
    public String loginAtual() {
        return normalizar(autenticacao().getName());
    }

    @Override
    public boolean possuiPerfil(String... perfis) {
        return autenticacao().getAuthorities().stream()
                .anyMatch(autoridade -> Arrays.stream(perfis)
                        .anyMatch(perfil -> ("ROLE_" + perfil).equals(autoridade.getAuthority())));
    }

    @Override
    public void exigirAcessoTotal(String recurso) {
        if (!escopoAtual().irrestrito()) {
            trilha.registrarNegativa(recurso, null, Map.of("motivo", "acesso restrito"));
            throw new AcessoNegadoExcecao("Seu acesso é restrito a alguns planos ou patrocinadores"
                    + " e não permite esta operação.");
        }
    }

    @Override
    public void exigirPermissao(UUID planoId, UUID patrocinadorId, String recurso) {
        if (!escopoAtual().permite(planoId, patrocinadorId)) {
            trilha.registrarNegativa(recurso, null, Map.of("planoId", planoId, "patrocinadorId", patrocinadorId));
            throw new AcessoNegadoExcecao("Seu acesso não inclui este plano e patrocinador.");
        }
    }

    public List<AutorizacaoSaida> listar() {
        return autorizacoes.findAllByOrderByLogin().stream().map(AcessoServico::saida).toList();
    }

    public AutorizacaoSaida incluir(AutorizacaoEntrada dados) {
        if (dados.planoId() == null && dados.patrocinadorId() == null) {
            throw new RegraNegocioExcecao("Escolha um plano, um patrocinador ou os dois.");
        }
        String login = normalizar(dados.login());
        boolean repetida = autorizacoes.findByLogin(login).stream()
                .anyMatch(item -> Objects.equals(item.planoId, dados.planoId())
                        && Objects.equals(item.patrocinadorId, dados.patrocinadorId()));
        if (repetida) {
            throw new ConflitoExcecao("Este usuário já tem esta autorização.");
        }
        AutorizacaoAcesso autorizacao = new AutorizacaoAcesso();
        autorizacao.login = login;
        autorizacao.planoId = dados.planoId();
        autorizacao.patrocinadorId = dados.patrocinadorId();
        autorizacoes.saveAndFlush(autorizacao);
        return auditar(Acao.INCLUSAO, autorizacao);
    }

    /**
     * Remove uma autorização. A última de um gestor ou atendente exige confirmação, pois sem
     * nenhuma autorização esses perfis passam a ver todo o fundo.
     */
    public void excluir(UUID id, boolean confirmada) {
        AutorizacaoAcesso autorizacao = autorizacoes.findById(id)
                .orElseThrow(() -> new NaoEncontradoExcecao("Autorização não encontrada."));
        if (!confirmada && autorizacoes.findByLogin(autorizacao.login).size() == 1) {
            throw new RegraNegocioExcecao("Esta é a última autorização do usuário. Sem ela, um gestor ou atendente"
                    + " passa a ver todos os planos e patrocinadores.");
        }
        autorizacoes.delete(autorizacao);
        auditar(Acao.EXCLUSAO, autorizacao);
    }

    private AutorizacaoSaida auditar(Acao acao, AutorizacaoAcesso autorizacao) {
        trilha.registrar(acao, "autorizacao", autorizacao.id, List.of(), Map.of("autorizacao", saida(autorizacao)));
        return saida(autorizacao);
    }

    private static AutorizacaoSaida saida(AutorizacaoAcesso autorizacao) {
        return new AutorizacaoSaida(autorizacao.id, autorizacao.login, autorizacao.planoId,
                autorizacao.patrocinadorId);
    }

    private static String normalizar(String login) {
        return login.strip().toLowerCase(Locale.ROOT);
    }

    private static Authentication autenticacao() {
        return Objects.requireNonNull(SecurityContextHolder.getContext().getAuthentication(),
                "Operação executada sem usuário autenticado.");
    }

    record AutorizacaoEntrada(@NotBlank @Size(max = 255) String login, UUID planoId, UUID patrocinadorId) {
    }

    record AutorizacaoSaida(UUID id, String login, UUID planoId, UUID patrocinadorId) {
    }
}
