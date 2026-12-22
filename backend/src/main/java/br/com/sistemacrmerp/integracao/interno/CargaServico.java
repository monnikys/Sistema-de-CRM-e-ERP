package br.com.sistemacrmerp.integracao.interno;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.com.sistemacrmerp.acesso.ControleAcesso;
import br.com.sistemacrmerp.auditoria.Acao;
import br.com.sistemacrmerp.auditoria.TrilhaAuditoria;
import br.com.sistemacrmerp.comum.Cifrador;
import br.com.sistemacrmerp.comum.ConflitoExcecao;
import br.com.sistemacrmerp.comum.NaoEncontradoExcecao;
import br.com.sistemacrmerp.comum.Pagina;
import br.com.sistemacrmerp.integracao.interno.CargaRepositorio.Carga;
import br.com.sistemacrmerp.integracao.interno.CargaRepositorio.LinhaCifrada;
import br.com.sistemacrmerp.integracao.interno.CargaRepositorio.Rejeicao;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.security.concurrent.DelegatingSecurityContextRunnable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/**
 * Recebe arquivos de participantes e acompanha o processamento, feito em segundo plano.
 *
 * <p>Uma carga pode tocar qualquer plano; por isso, exige acesso total ao fundo.
 */
@Service
class CargaServico {

    static final int TAMANHO_PAGINA = 20;
    static final int MAXIMO_REJEICOES = 500;
    /** Tempo sem avanço depois do qual uma carga pode ser retomada, por exemplo, após uma queda. */
    static final Duration SEM_AVANCO = Duration.ofMinutes(10);

    private final CargaRepositorio cargas;
    private final ProcessadorCarga processador;
    private final ControleAcesso acesso;
    private final TrilhaAuditoria trilha;
    private final Cifrador cifrador;
    private final JsonMapper json;
    private final TransactionTemplate transacao;
    private final TaskExecutor fila;

    CargaServico(CargaRepositorio cargas, ProcessadorCarga processador, ControleAcesso acesso,
            TrilhaAuditoria trilha, Cifrador cifrador, JsonMapper json, TransactionTemplate transacao,
            @Qualifier("filaDeCargas") TaskExecutor fila) {
        this.cargas = cargas;
        this.processador = processador;
        this.acesso = acesso;
        this.trilha = trilha;
        this.cifrador = cifrador;
        this.json = json;
        this.transacao = transacao;
        this.fila = fila;
    }

    Detalhe receber(String nomeArquivo, byte[] conteudo) {
        acesso.exigirAcessoTotal("carga");
        List<LinhaCifrada> linhas = LeitorArquivo.ler(conteudo).stream()
                .map(linha -> new LinhaCifrada(linha.numero(), cifrador.cifrar(ProcessadorCarga.CAMPO_CIFRADO,
                        json.writeValueAsString(linha.campos()))))
                .toList();
        UUID id = UUID.randomUUID();
        String arquivo = nomeArquivo == null || nomeArquivo.isBlank() ? "sem nome"
                : nomeArquivo.substring(0, Math.min(200, nomeArquivo.length()));
        String usuario = SecurityContextHolder.getContext().getAuthentication().getName();
        transacao.executeWithoutResult(situacao -> {
            cargas.incluir(id, arquivo, usuario);
            cargas.incluirLinhas(id, linhas);
            trilha.registrar(Acao.IMPORTACAO, "carga", id, List.of(), Map.of("linhas", linhas.size()));
        });
        enfileirar(id);
        return buscar(id);
    }

    /** Tenta de novo as linhas rejeitadas, por exemplo, depois de cadastrar o plano que faltava. */
    Detalhe reprocessar(UUID id) {
        acesso.exigirAcessoTotal("carga");
        buscar(id);
        transacao.executeWithoutResult(situacao -> {
            if (!cargas.retomar(id, SEM_AVANCO)) {
                throw new ConflitoExcecao("Esta carga ainda está em processamento.");
            }
            cargas.devolverRejeitadas(id);
            trilha.registrar(Acao.IMPORTACAO, "carga", id, List.of(), Map.of("reprocessamento", true));
        });
        enfileirar(id);
        return buscar(id);
    }

    /** Leva o usuário junto, para que as alterações da carga fiquem em nome dele na auditoria. */
    private void enfileirar(UUID id) {
        fila.execute(new DelegatingSecurityContextRunnable(() -> processador.processar(id)));
    }

    Pagina<Carga> listar(int numero) {
        acesso.exigirAcessoTotal("carga");
        return new Pagina<>(cargas.listar(TAMANHO_PAGINA, (long) numero * TAMANHO_PAGINA), numero, TAMANHO_PAGINA,
                cargas.quantidade());
    }

    Detalhe buscar(UUID id) {
        acesso.exigirAcessoTotal("carga");
        Carga carga = cargas.buscar(id).orElseThrow(() -> new NaoEncontradoExcecao("Carga não encontrada."));
        return new Detalhe(carga, cargas.rejeicoes(id, MAXIMO_REJEICOES));
    }

    /** Carga com as primeiras rejeições; os motivos não repetem os valores do arquivo. */
    record Detalhe(Carga carga, List<Rejeicao> rejeicoes) {
    }
}
