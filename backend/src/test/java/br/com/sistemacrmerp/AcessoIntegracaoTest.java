package br.com.sistemacrmerp;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercita a restrição por plano e patrocinador, com dois patrocinadores no mesmo plano.
 */
class AcessoIntegracaoTest extends TesteIntegracao {

    private static final RequestPostProcessor RH = usuario("RH.Alfa", "rh-patrocinador");

    private String plano;
    private String outroPlano;
    private String alfa;
    private String beta;
    private String empregadaAlfa;
    private String empregadoBeta;

    @BeforeEach
    void prepararFundo() {
        limparBanco();
        alfa = criarPatrocinador();
        beta = criarPatrocinador("11.222.333/0001-81", "Empresa Beta");
        plano = criarPlano("1990.0001-11", "BD", "ATIVO", "null");
        outroPlano = criarPlano("2006.0002-22", "CD", "ATIVO", "null");
        vincular(plano, alfa, null);
        vincular(plano, beta, null);
        vincular(outroPlano, beta, null);
        empregadaAlfa = criarParticipante();
        empregadoBeta = criarParticipante(OUTRO_CPF, "Bruno Souza");
        inscrever(empregadaAlfa, plano, alfa, "1", "ATIVO", "2000-01-01");
        inscrever(empregadaAlfa, outroPlano, beta, "9", "DESLIGADO", "2000-01-01");
        inscrever(empregadoBeta, plano, beta, "2", "ATIVO", "2000-01-01");
    }

    @Test
    void rhVeSomenteOsParticipantesDoSeuPatrocinador() {
        assertThat(chamar(RH, HttpMethod.POST, "/api/participantes/pesquisa", "{}"))
                .as("sem autorização cadastrada").bodyJson().extractingPath("$.total").isEqualTo(0);
        autorizar("rh.alfa", null, alfa);
        assertThat(chamar("gestor", HttpMethod.PUT, "/api/participantes/" + empregadaAlfa + "/dados-bancarios", """
                {"banco": "001", "agencia": "1234", "conta": "98765-4", "versao": %d}
                """.formatted(jdbc.queryForObject("SELECT versao FROM pessoa WHERE nome = 'Ana Souza'", Long.class))))
                .hasStatusOk();

        assertThat(chamar(RH, HttpMethod.POST, "/api/participantes/pesquisa", "{\"texto\": \"souza\"}"))
                .bodyJson().isLenientlyEqualTo("""
                        {"total": 1, "itens": [{"nome": "Ana Souza", "quantidadeInscricoes": 1}]}
                        """);
        assertThat(chamar(RH, HttpMethod.POST, "/api/participantes/pesquisa", "{\"texto\": \"" + OUTRO_CPF + "\"}"))
                .bodyJson().extractingPath("$.total").isEqualTo(0);
        assertThat(chamar(RH, HttpMethod.POST, "/api/participantes/pesquisa",
                "{\"planoId\": \"" + outroPlano + "\"}"))
                .as("a inscrição no outro plano é de outro patrocinador")
                .bodyJson().extractingPath("$.total").isEqualTo(0);
        assertThat(chamar(RH, HttpMethod.GET, "/api/participantes/" + empregadaAlfa, null)).hasStatusOk()
                .bodyJson().extractingPath("$.inscricoes[*].matricula").asArray().containsExactly("1");
        assertThat(chamar(RH, HttpMethod.GET, "/api/participantes/" + empregadaAlfa, null))
                .as("dados bancários").bodyJson().extractingPath("$.dadosBancarios").isNull();

        assertThat(chamar(RH, HttpMethod.GET, "/api/participantes/" + empregadoBeta, null)).hasStatus(404);
        assertThat(ultimaNegativa()).contains(empregadoBeta, "RH.Alfa".toLowerCase());
    }

    @Test
    void rhVeSomenteASuaParteDaEstruturaENaoAlteraNada() {
        autorizar("rh.alfa", null, alfa);

        assertThat(chamar(RH, HttpMethod.GET, "/api/planos", null))
                .bodyJson().extractingPath("$[*].id").asArray().containsExactly(plano);
        assertThat(chamar(RH, HttpMethod.GET, "/api/planos/" + plano, null))
                .bodyJson().extractingPath("$.convenios[*].patrocinadorId").asArray().containsExactly(alfa);
        assertThat(chamar(RH, HttpMethod.GET, "/api/planos/" + outroPlano, null)).hasStatus(404);
        assertThat(chamar(RH, HttpMethod.GET, "/api/patrocinadores", null))
                .bodyJson().extractingPath("$[*].id").asArray().containsExactly(alfa);

        assertThat(chamar(RH, HttpMethod.POST, "/api/participantes/" + empregadaAlfa + "/inscricoes", "{}"))
                .hasStatus(403);
        assertThat(ultimaNegativa()).contains("/inscricoes", "POST");
    }

    @Test
    void gestorRestritoSoAlteraOQueEstaNoSeuPlano() {
        autorizar("gestor.restrito", outroPlano, null);
        RequestPostProcessor restrito = usuario("gestor.restrito", "gestor");

        assertThat(chamar(restrito, HttpMethod.GET, "/api/patrocinadores", null))
                .bodyJson().extractingPath("$[*].id").asArray().containsExactly(beta);
        assertThat(chamar(restrito, HttpMethod.GET, "/api/participantes/" + empregadoBeta, null)).hasStatus(404);
        String caminho = "/api/participantes/" + empregadaAlfa + "/inscricoes";
        assertThat(chamar(restrito, HttpMethod.POST, caminho, inscricaoJson(plano, beta, "3", "ATIVO", "2001-01-01")))
                .hasStatus(403).bodyJson().extractingPath("$.detail").asString().contains("não inclui este plano");
        String foraDoEscopo = jdbc.queryForObject("SELECT id FROM inscricao WHERE matricula = '1'", String.class);
        assertThat(chamar(restrito, HttpMethod.PUT, caminho + "/" + foraDoEscopo,
                inscricaoJson(plano, alfa, "1", "DESLIGADO", "2000-01-01"))).hasStatus(404);
        assertThat(chamar(restrito, HttpMethod.POST, "/api/planos",
                planoJson("2010.0003-33", "CV", "ATIVO", "null"))).hasStatus(403);
        assertThat(chamar(restrito, HttpMethod.POST, "/api/participantes", """
                {"cpf": "123.456.789-09", "nome": "Nova", "dataNascimento": "1990-01-01"}
                """)).hasStatus(403);
        assertThat(chamar(restrito, HttpMethod.GET, "/api/sessao", null))
                .bodyJson().extractingPath("$.acessoRestrito").isEqualTo(true);
    }

    @Test
    void somenteAdministradorMantemAutorizacoes() {
        assertThat(chamar("gestor", HttpMethod.GET, "/api/autorizacoes", null)).hasStatus(403);
        String id = autorizar("Gestor.Teste", plano, null);
        assertThat(chamar("administrador", HttpMethod.POST, "/api/autorizacoes",
                autorizacaoJson("gestor.teste", plano, null))).hasStatus(409);
        assertThat(chamar("administrador", HttpMethod.POST, "/api/autorizacoes",
                autorizacaoJson("gestor.teste", null, null))).hasStatus(422);

        assertThat(chamar("administrador", HttpMethod.DELETE, "/api/autorizacoes/" + id, null))
                .as("a última autorização exige confirmação").hasStatus(422);
        assertThat(chamar("administrador", HttpMethod.DELETE, "/api/autorizacoes/" + id + "?confirmada=true", null))
                .hasStatus(204);
        assertThat(chamar("gestor", HttpMethod.GET, "/api/planos", null))
                .bodyJson().extractingPath("$").asArray().hasSize(2);
    }

    private String autorizar(String login, String planoId, String patrocinadorId) {
        var resultado = chamar("administrador", HttpMethod.POST, "/api/autorizacoes",
                autorizacaoJson(login, planoId, patrocinadorId));
        assertThat(resultado).hasStatus(201);
        return ler(resultado, "$.id");
    }

    private static String autorizacaoJson(String login, String planoId, String patrocinadorId) {
        return "{\"login\": \"%s\", \"planoId\": %s, \"patrocinadorId\": %s}".formatted(login,
                planoId == null ? "null" : "\"" + planoId + "\"",
                patrocinadorId == null ? "null" : "\"" + patrocinadorId + "\"");
    }

    private String ultimaNegativa() {
        return jdbc.queryForObject("""
                SELECT row_to_json(r)::text FROM registro_auditoria r
                WHERE acao = 'ACESSO_NEGADO' ORDER BY id DESC LIMIT 1
                """, String.class);
    }
}
