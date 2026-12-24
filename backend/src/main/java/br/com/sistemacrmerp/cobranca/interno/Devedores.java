package br.com.sistemacrmerp.cobranca.interno;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.com.sistemacrmerp.acesso.ControleAcesso;
import br.com.sistemacrmerp.acesso.Escopo;
import br.com.sistemacrmerp.auditoria.TrilhaAuditoria;
import br.com.sistemacrmerp.comum.NaoEncontradoExcecao;
import br.com.sistemacrmerp.comum.RegraNegocioExcecao;
import br.com.sistemacrmerp.pessoas.ConsultaPessoas;
import br.com.sistemacrmerp.pessoas.ConsultaPessoas.PessoaInscrita;
import br.com.sistemacrmerp.pessoas.ConsultaPessoas.PlanoInscrito;
import org.springframework.stereotype.Component;

/**
 * O que a cobrança mensal e a avulsa têm em comum: conferir quem deve e emitir.
 */
@Component
class Devedores {

    private final ConsultaPessoas pessoas;
    private final CobrancaRepositorio cobrancas;
    private final ControleAcesso acesso;
    private final TrilhaAuditoria trilha;
    private final Clock relogio;

    Devedores(ConsultaPessoas pessoas, CobrancaRepositorio cobrancas, ControleAcesso acesso, TrilhaAuditoria trilha,
            Clock relogio) {
        this.pessoas = pessoas;
        this.cobrancas = cobrancas;
        this.acesso = acesso;
        this.trilha = trilha;
        this.relogio = relogio;
    }

    /** Fora do escopo, a resposta é igual à de um cadastro inexistente, mas a tentativa fica registrada. */
    PessoaInscrita pessoaVisivel(UUID id) {
        PessoaInscrita pessoa = pessoas.inscricoes(id).orElseThrow(Devedores::pessoaNaoEncontrada);
        Escopo escopo = acesso.escopoAtual();
        if (!escopo.irrestrito() && pessoa.inscricoes().stream().noneMatch(inscricao ->
                escopo.permite(inscricao.planoId(), inscricao.patrocinadorId()))) {
            trilha.registrarNegativa("participante", id, Map.of("motivo", "fora do escopo"));
            throw pessoaNaoEncontrada();
        }
        return pessoa;
    }

    PlanoInscrito inscricao(UUID pessoaId, UUID planoId, UUID patrocinadorId) {
        return pessoaVisivel(pessoaId).inscricoes().stream()
                .filter(item -> item.planoId().equals(planoId) && item.patrocinadorId().equals(patrocinadorId))
                .findFirst().orElseThrow(() ->
                        new RegraNegocioExcecao("A pessoa não está inscrita neste plano por este patrocinador."));
    }

    static void exigirValor(Composicao composicao) {
        if (composicao.total().signum() == 0) {
            throw new RegraNegocioExcecao("Informe ao menos um valor maior que zero.");
        }
    }

    /** Numera e grava as cobranças. */
    void emitir(List<Cobranca> novas) {
        List<Long> numeros = cobrancas.proximosNumeros(novas.size());
        // O banco guarda microssegundos; truncar mantém o valor igual ao que será lido.
        Instant agora = relogio.instant().truncatedTo(ChronoUnit.MICROS);
        String autor = acesso.loginAtual();
        for (int i = 0; i < novas.size(); i++) {
            Cobranca cobranca = novas.get(i);
            cobranca.numero = numeros.get(i);
            cobranca.criadaPor = autor;
            cobranca.criadaEm = agora;
            cobranca.atualizadaEm = agora;
        }
        cobrancas.saveAllAndFlush(novas);
    }

    private static NaoEncontradoExcecao pessoaNaoEncontrada() {
        return new NaoEncontradoExcecao("Participante não encontrado.");
    }
}
