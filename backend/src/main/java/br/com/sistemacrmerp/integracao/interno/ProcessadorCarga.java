package br.com.sistemacrmerp.integracao.interno;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import br.com.sistemacrmerp.comum.Cifrador;
import br.com.sistemacrmerp.comum.ConflitoExcecao;
import br.com.sistemacrmerp.comum.RegraNegocioExcecao;
import br.com.sistemacrmerp.estrutura.ConsultaEstrutura;
import br.com.sistemacrmerp.pessoas.ImportacaoParticipantes;
import br.com.sistemacrmerp.pessoas.ImportacaoParticipantes.ParticipanteImportado;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Processa as linhas pendentes de uma carga, cada uma em sua transação: uma linha rejeitada não
 * impede as demais, e uma interrupção não perde o que já foi gravado.
 */
@Component
class ProcessadorCarga {

    static final String CAMPO_CIFRADO = "carga.linha";

    private static final Logger LOG = LoggerFactory.getLogger(ProcessadorCarga.class);
    private static final int LINHAS_POR_AVISO = 100;
    private static final TypeReference<Map<String, String>> MAPA = new TypeReference<>() {
    };
    private static final DateTimeFormatter DATA_BRASILEIRA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private final CargaRepositorio cargas;
    private final ImportacaoParticipantes importacao;
    private final ConsultaEstrutura estrutura;
    private final Cifrador cifrador;
    private final JsonMapper json;
    private final TransactionTemplate transacao;

    ProcessadorCarga(CargaRepositorio cargas, ImportacaoParticipantes importacao, ConsultaEstrutura estrutura,
            Cifrador cifrador, JsonMapper json, TransactionTemplate transacao) {
        this.cargas = cargas;
        this.importacao = importacao;
        this.estrutura = estrutura;
        this.cifrador = cifrador;
        this.json = json;
        this.transacao = transacao;
    }

    void processar(UUID carga) {
        try {
            int processadas = 0;
            for (int numero : cargas.pendentes(carga)) {
                processarLinha(carga, numero);
                if (++processadas % LINHAS_POR_AVISO == 0) {
                    cargas.atualizar(carga, "PROCESSANDO");
                }
            }
            cargas.atualizar(carga, "CONCLUIDA");
        } catch (RuntimeException falha) {
            LOG.error("Carga {} interrompida", carga, falha);
            cargas.atualizar(carga, "INTERROMPIDA");
        }
    }

    private void processarLinha(UUID carga, int numero) {
        try {
            transacao.executeWithoutResult(situacao -> cargas.reservar(carga, numero).ifPresent(conteudo -> {
                Map<String, String> campos = json.readValue(cifrador.decifrar(CAMPO_CIFRADO, conteudo), MAPA);
                var resultado = importacao.importar(converter(campos), Map.of("cargaId", carga, "linha", numero));
                cargas.aceitar(carga, numero, resultado.name());
            }));
        } catch (RegraNegocioExcecao | ConflitoExcecao excecao) {
            cargas.rejeitar(carga, numero, limitar(excecao.getMessage()));
        } catch (RuntimeException excecao) {
            // Só o tipo do erro vai para o log: a mensagem poderia repetir dados da linha.
            LOG.warn("Erro inesperado na linha {} da carga {}: {}", numero, carga, excecao.getClass().getName());
            cargas.rejeitar(carga, numero, "Erro inesperado ao gravar a linha. Tente reprocessar a carga.");
        }
    }

    private ParticipanteImportado converter(Map<String, String> campos) {
        UUID plano = estrutura.planoPorCnpb(texto(campos, "cnpb"))
                .orElseThrow(() -> new RegraNegocioExcecao("cnpb: plano não cadastrado."));
        UUID patrocinador = estrutura.patrocinadorPorCnpj(texto(campos, "cnpj_patrocinador"))
                .orElseThrow(() -> new RegraNegocioExcecao("cnpj_patrocinador: patrocinador não cadastrado."));
        return new ParticipanteImportado(texto(campos, "cpf"), texto(campos, "nome"),
                data(campos, "data_nascimento"), texto(campos, "email"), texto(campos, "telefone"), plano,
                patrocinador, texto(campos, "matricula"),
                texto(campos, "situacao").toUpperCase(Locale.ROOT).replace(' ', '_'), data(campos, "data_inscricao"));
    }

    private static String texto(Map<String, String> campos, String nome) {
        String valor = campos.get(nome);
        return valor == null ? "" : valor;
    }

    /** Aceita os formatos AAAA-MM-DD e DD/MM/AAAA. */
    private static LocalDate data(Map<String, String> campos, String nome) {
        String valor = texto(campos, nome);
        try {
            return valor.contains("/") ? LocalDate.parse(valor, DATA_BRASILEIRA) : LocalDate.parse(valor);
        } catch (DateTimeParseException excecao) {
            throw new RegraNegocioExcecao(nome + ": use o formato DD/MM/AAAA ou AAAA-MM-DD.");
        }
    }

    private static String limitar(String mensagem) {
        return mensagem.length() <= 500 ? mensagem : mensagem.substring(0, 500);
    }
}
