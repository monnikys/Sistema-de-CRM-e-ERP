package br.com.sistemacrmerp;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Importa arquivos de participantes pela API e confere o painel de cargas.
 */
class CargaIntegracaoTest extends TesteIntegracao {

    private static final RequestPostProcessor GESTOR = usuario("gestor.teste", "gestor");
    private static final String CABECALHO =
            "cpf;nome;data_nascimento;email;telefone;cnpb;cnpj_patrocinador;matricula;situacao;data_inscricao\n";
    private static final String ANA =
            "529.982.247-25;Ana Souza;10/05/1970;ana@exemplo.com.br;;1990.0001-11;12.ABC.345/01DE-35;1;ATIVO;01/03/1995\n";
    private static final String BRUNO =
            "11144477735;Bruno Conceição;1985-08-20;;;2006000222;12ABC34501DE35;2;ativo;2012-07-01\n";

    @BeforeEach
    void prepararFundo() {
        limparBanco();
        vincular(criarPlano("1990.0001-11", "BD", "ATIVO", "null"), criarPatrocinador(), null);
    }

    @Test
    void importaRejeitaEReprocessaDepoisDeCadastrarOPlano() {
        String carga = importar(CABECALHO + ANA + BRUNO
                + "111.111.111-11;Inválida;10/05/1970;;;1990.0001-11;12ABC34501DE35;3;ATIVO;01/03/1995\n"
                + "12345678909;Data errada;31/02/1970;;;1990.0001-11;12ABC34501DE35;4;ATIVO;01/03/1995\n");

        var resultado = concluida(carga);
        assertThat(resultado).bodyJson().isLenientlyEqualTo("""
                {"carga": {"total": 4, "incluidas": 1, "rejeitadas": 3, "usuario": "gestor.teste"},
                 "rejeicoes": [{"linha": 3, "motivo": "cnpb: plano não cadastrado."},
                               {"linha": 4, "motivo": "cpf: CPF inválido."},
                               {"linha": 5, "motivo": "data_nascimento: use o formato DD/MM/AAAA ou AAAA-MM-DD."}]}
                """);
        assertThat(jdbc.queryForList("SELECT coalesce(conteudo, 'apagado') FROM carga_linha ORDER BY numero",
                String.class)).first().isEqualTo("apagado");
        assertThat(jdbc.queryForObject("SELECT string_agg(conteudo, '') FROM carga_linha", String.class))
                .doesNotContain("11144477735", "Bruno");

        String patrocinador = jdbc.queryForObject("SELECT id FROM patrocinador", String.class);
        vincular(criarPlano("2006.0002-22", "CD", "ATIVO", "null"), patrocinador, null);
        assertThat(chamar("gestor", HttpMethod.POST, "/api/cargas/" + carga + "/reprocessamento", null))
                .hasStatus(202);
        assertThat(concluida(carga)).bodyJson().isLenientlyEqualTo("""
                {"carga": {"incluidas": 2, "rejeitadas": 2}}
                """);
        assertThat(chamar("auditor", HttpMethod.GET, "/api/auditoria?acao=IMPORTACAO", null)).bodyJson()
                .extractingPath("$.itens[0]").convertTo(InstanceOfAssertFactories.MAP)
                .containsEntry("usuario", "gestor.teste").extractingByKey("detalhes")
                .isEqualTo(Map.of("cargaId", carga, "linha", 3, "resultado", "INCLUIDA"));
    }

    @Test
    void repetirOArquivoNaoDuplicaEAtualizaSomenteOQueMudou() {
        concluida(importar(CABECALHO + ANA));
        assertThat(concluida(importar(CABECALHO + ANA)))
                .bodyJson().extractingPath("$.carga.semAlteracao").isEqualTo(1);

        String alterada = ANA.replace("Ana Souza", "Ana Conceição").replace("ana@exemplo.com.br", "")
                .replace(";ATIVO;", ";ASSISTIDO;");
        String carga = importar((CABECALHO + alterada).getBytes(Charset.forName("windows-1252")));
        assertThat(concluida(carga)).bodyJson().extractingPath("$.carga.atualizadas").isEqualTo(1);

        String pessoa = jdbc.queryForObject("SELECT id FROM pessoa", String.class);
        assertThat(chamar("gestor", HttpMethod.GET, "/api/participantes/" + pessoa, null)).bodyJson()
                .isLenientlyEqualTo("""
                        {"nome": "Ana Conceição", "email": "ana@exemplo.com.br",
                         "inscricoes": [{"situacao": "ASSISTIDO", "matricula": "1"}]}
                        """);
    }

    @Test
    void recusaArquivoSemColunasOuVazio() {
        assertThat(enviar("cpf;nome\n1;Ana\n".getBytes(StandardCharsets.UTF_8), GESTOR)).hasStatus(422)
                .bodyJson().extractingPath("$.detail").asString().contains("data_nascimento", "cnpb");
        assertThat(enviar(CABECALHO.getBytes(StandardCharsets.UTF_8), GESTOR)).hasStatus(422);
    }

    @Test
    void somenteGestorComAcessoTotalImporta() {
        byte[] arquivo = (CABECALHO + ANA).getBytes(StandardCharsets.UTF_8);
        assertThat(enviar(arquivo, usuario("atendente.teste", "atendente"))).hasStatus(403);
        String patrocinador = jdbc.queryForObject("SELECT id FROM patrocinador", String.class);
        assertThat(chamar("administrador", HttpMethod.POST, "/api/autorizacoes",
                "{\"login\": \"restrito\", \"patrocinadorId\": \"" + patrocinador + "\"}")).hasStatus(201);
        assertThat(enviar(arquivo, usuario("restrito", "gestor"))).hasStatus(403);
        assertThat(chamar(usuario("restrito", "gestor"), HttpMethod.GET, "/api/cargas", null)).hasStatus(403);
    }

    private String importar(String conteudo) {
        return importar(conteudo.getBytes(StandardCharsets.UTF_8));
    }

    private String importar(byte[] conteudo) {
        MvcTestResult resultado = enviar(conteudo, GESTOR);
        assertThat(resultado).hasStatus(202);
        return ler(resultado, "$.carga.id");
    }

    private MvcTestResult enviar(byte[] conteudo, RequestPostProcessor usuario) {
        return mvc.post().uri("/api/cargas").multipart().file("arquivo", conteudo).with(usuario).exchange();
    }

    private MvcTestResult concluida(String carga) {
        return await().atMost(20, TimeUnit.SECONDS).until(
                () -> chamar("gestor", HttpMethod.GET, "/api/cargas/" + carga, null),
                resultado -> ler(resultado, "$.carga.situacao").equals("CONCLUIDA"));
    }
}
