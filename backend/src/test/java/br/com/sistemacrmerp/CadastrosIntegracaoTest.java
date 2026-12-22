package br.com.sistemacrmerp;

import java.io.UnsupportedEncodingException;
import java.util.UUID;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

/**
 * Exercita os cadastros pela API, com um PostgreSQL real: um fundo fictício com um plano BD e
 * um CD, regras de vigência e de inscrição, e permissões por perfil.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class CadastrosIntegracaoTest {

    private static final String CPF = "529.982.247-25";

    @Container
    @ServiceConnection
    static PostgreSQLContainer banco = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void limparBanco() {
        jdbc.execute("TRUNCATE entidade, plano, regulamento, patrocinador, convenio_adesao, pessoa, inscricao");
    }

    @Test
    void cadastraFundoComPlanoBdECdEParticipanteNosDois() {
        assertThat(chamar("administrador", HttpMethod.PUT, "/api/entidade", """
                {"cnpj": "11.222.333/0001-81", "razaoSocial": "Fundo Exemplo", "sigla": "FEX", "versao": 0}
                """)).hasStatusOk();
        String patrocinador = criarPatrocinador();
        String bd = criarPlano("1990.0001-11", "BD", "FECHADO_A_NOVAS_ADESOES", "\"2005-12-31\"");
        String cd = criarPlano("2006.0002-22", "CD", "ATIVO", "null");
        vincular(bd, patrocinador, null);
        vincular(cd, patrocinador, null);
        String pessoa = criarParticipante();

        assertThat(inscrever(pessoa, bd, patrocinador, "100", "ASSISTIDO", "1995-03-01")).hasStatus(201);
        assertThat(inscrever(pessoa, cd, patrocinador, "100", "ATIVO", "2010-03-01")).hasStatus(201);

        assertThat(chamar("atendente", HttpMethod.GET, "/api/participantes/" + pessoa, null))
                .hasStatusOk().bodyJson().isLenientlyEqualTo("""
                        {"cpf": "***.982.247-**", "inscricoes": [
                            {"situacao": "ASSISTIDO"}, {"situacao": "ATIVO"}]}
                        """);
        assertThat(chamar("atendente", HttpMethod.GET, "/api/planos", null)).hasStatusOk()
                .bodyJson().extractingPath("$[*].modalidade").asArray().containsExactly("BD", "CD");
    }

    @Test
    void calculaVigenciaDosRegulamentos() {
        String plano = criarPlano("1990.0001-11", "CV", "ATIVO", "null");
        String caminho = "/api/planos/" + plano + "/regulamentos";
        assertThat(regulamento(caminho, "Segundo", "2010-01-01")).hasStatus(201);
        assertThat(regulamento(caminho, "Futuro", "2999-01-01")).hasStatus(201);

        assertThat(regulamento(caminho, "Primeiro", "1990-01-01")).hasStatus(201);
        assertThat(chamar("gestor", HttpMethod.GET, "/api/planos/" + plano, null))
                .bodyJson().isLenientlyEqualTo("""
                        {"regulamentos": [
                            {"identificacao": "Primeiro", "fimVigencia": "2009-12-31", "vigente": false},
                            {"identificacao": "Segundo", "fimVigencia": "2998-12-31", "vigente": true},
                            {"identificacao": "Futuro", "fimVigencia": null, "vigente": false}]}
                        """);

        assertThat(regulamento(caminho, "Repetido", "2010-01-01")).hasStatus(409);
        assertThat(regulamento(caminho, "Anterior ao plano", "1980-01-01")).hasStatus(422);
    }

    @Test
    void recusaInscricaoForaDasRegrasDoPlano() {
        String patrocinador = criarPatrocinador();
        String fechado = criarPlano("1990.0001-11", "BD", "FECHADO_A_NOVAS_ADESOES", "\"2005-12-31\"");
        String pessoa = criarParticipante();

        assertThat(inscrever(pessoa, fechado, patrocinador, "1", "ATIVO", "2000-01-01"))
                .as("sem convênio de adesão").hasStatus(422);
        vincular(fechado, patrocinador, "2003-12-31");
        assertThat(inscrever(pessoa, fechado, patrocinador, "1", "ATIVO", "2004-01-01"))
                .as("depois do fim do convênio").hasStatus(422);
        String outro = criarPlano("1990.0003-33", "BD", "EM_EXTINCAO", "\"2005-12-31\"");
        vincular(outro, patrocinador, null);
        assertThat(inscrever(pessoa, outro, patrocinador, "1", "ATIVO", "2006-01-01"))
                .as("depois do fechamento do plano").hasStatus(422);
        assertThat(inscrever(pessoa, outro, patrocinador, "1", "ATIVO", "2005-12-31")).hasStatus(201);
        assertThat(inscrever(pessoa, outro, patrocinador, "2", "ATIVO", "2005-12-30"))
                .as("inscrição repetida").hasStatus(409);
    }

    @Test
    void validaDadosComMensagensEmPortugues() {
        assertThat(chamar("gestor", HttpMethod.POST, "/api/patrocinadores", """
                {"cnpj": "11.222.333/0001-99", "razaoSocial": " ", "tipo": "PATROCINADOR"}
                """)).hasStatus(400).bodyJson().isLenientlyEqualTo("""
                {"campos": {"cnpj": "CNPJ inválido", "razaoSocial": "não deve estar em branco"}}
                """);
        assertThat(chamar("gestor", HttpMethod.POST, "/api/planos", planoJson("1990.0001-11", "BD", "ATIVO",
                "\"2005-12-31\""))).hasStatus(422);
        assertThat(chamar("gestor", HttpMethod.POST, "/api/planos", planoJson("1990.0001-11", "XX", "ATIVO", "null")))
                .hasStatus(400);
    }

    @Test
    void recusaDuplicidadeEAlteracaoSobreVersaoAntiga() {
        String id = criarPatrocinador();
        assertThat(chamar("gestor", HttpMethod.POST, "/api/patrocinadores", patrocinadorJson("Outro", 0)))
                .hasStatus(409);
        String caminho = "/api/patrocinadores/" + id;
        assertThat(chamar("gestor", HttpMethod.PUT, caminho, patrocinadorJson("Alterado", 0))).hasStatusOk();
        assertThat(chamar("gestor", HttpMethod.PUT, caminho, patrocinadorJson("Atrasado", 0))).hasStatus(409);
    }

    @Test
    void vinculoNovoInvalidaEdicaoAntigaDoPlano() {
        String patrocinador = criarPatrocinador();
        String plano = criarPlano("1990.0001-11", "BD", "ATIVO", "null");
        vincular(plano, patrocinador, null);
        assertThat(chamar("gestor", HttpMethod.PUT, "/api/planos/" + plano,
                planoJson("1990.0001-11", "BD", "ATIVO", "null"))).hasStatus(409);
        assertThat(chamar("gestor", HttpMethod.GET, "/api/planos/" + plano, null))
                .bodyJson().extractingPath("$.versao").isNotEqualTo(0);
    }

    @Test
    void pesquisaPorCpfNomeEPlano() {
        String patrocinador = criarPatrocinador();
        String plano = criarPlano("1990.0001-11", "BD", "ATIVO", "null");
        vincular(plano, patrocinador, null);
        String pessoa = criarParticipante();

        assertThat(totalDaPesquisa("{\"texto\": \"529.982.247-25\"}")).isEqualTo(1);
        assertThat(totalDaPesquisa("{\"texto\": \"SOUZA\"}")).isEqualTo(1);
        assertThat(totalDaPesquisa("{\"texto\": \"%\"}")).as("curinga é texto comum").isZero();
        assertThat(totalDaPesquisa("{}")).isEqualTo(1);
        String porPlano = "{\"planoId\": \"" + plano + "\"}";
        assertThat(totalDaPesquisa(porPlano)).isZero();
        inscrever(pessoa, plano, patrocinador, "1", "ATIVO", "2000-01-01");
        assertThat(totalDaPesquisa(porPlano)).isEqualTo(1);
    }

    @Test
    void aplicaPermissoesPorPerfil() {
        String corpo = patrocinadorJson("Empresa", 0);
        assertThat(chamar("atendente", HttpMethod.POST, "/api/patrocinadores", corpo)).hasStatus(403);
        assertThat(chamar("sem-perfil", HttpMethod.GET, "/api/planos", null)).hasStatus(403);
        assertThat(chamar("sem-perfil", HttpMethod.POST, "/api/participantes/pesquisa", "{}")).hasStatus(403);
        assertThat(chamar("gestor", HttpMethod.PUT, "/api/entidade", "{}")).hasStatus(403);
        assertThat(mvc.get().uri("/api/planos")).hasStatus(401);
    }

    @Test
    void erroDeDuplicidadeNoBancoNaoExpoeCpf() {
        criarParticipante();
        assertThatExceptionOfType(DataIntegrityViolationException.class).isThrownBy(() -> jdbc.update("""
                INSERT INTO pessoa (id, cpf, nome, data_nascimento, versao)
                VALUES (?, '52998224725', 'Outra', DATE '1980-01-01', 0)
                """, UUID.randomUUID()))
                .satisfies(excecao -> assertThat(excecao.getMostSpecificCause().getMessage())
                        .doesNotContain("52998224725"));
    }

    private String criarPatrocinador() {
        return criar("/api/patrocinadores", patrocinadorJson("Empresa Exemplo", 0));
    }

    private static String patrocinadorJson(String razaoSocial, int versao) {
        return """
                {"cnpj": "12.ABC.345/01DE-35", "razaoSocial": "%s", "tipo": "PATROCINADOR", "versao": %d}
                """.formatted(razaoSocial, versao);
    }

    private String criarPlano(String cnpb, String modalidade, String situacao, String fechamento) {
        return criar("/api/planos", planoJson(cnpb, modalidade, situacao, fechamento));
    }

    private static String planoJson(String cnpb, String modalidade, String situacao, String fechamento) {
        return """
                {"cnpb": "%s", "nome": "Plano %2$s", "modalidade": "%2$s", "situacao": "%3$s",
                 "dataInicio": "1990-01-01", "dataFechamento": %4$s, "versao": 0}
                """.formatted(cnpb, modalidade, situacao, fechamento);
    }

    private String criarParticipante() {
        return criar("/api/participantes", """
                {"cpf": "%s", "nome": "Ana Souza", "dataNascimento": "1970-05-10"}
                """.formatted(CPF));
    }

    private void vincular(String plano, String patrocinador, String fim) {
        assertThat(chamar("gestor", HttpMethod.POST, "/api/planos/" + plano + "/convenios", """
                {"patrocinadorId": "%s", "dataInicio": "1990-01-01", "dataFim": %s}
                """.formatted(patrocinador, fim == null ? "null" : "\"" + fim + "\""))).hasStatus(201);
    }

    private MvcTestResult regulamento(String caminho, String identificacao, String inicio) {
        return chamar("gestor", HttpMethod.POST, caminho, """
                {"identificacao": "%s", "inicioVigencia": "%s"}
                """.formatted(identificacao, inicio));
    }

    private MvcTestResult inscrever(String pessoa, String plano, String patrocinador, String matricula,
            String situacao, String data) {
        return chamar("gestor", HttpMethod.POST, "/api/participantes/" + pessoa + "/inscricoes", """
                {"planoId": "%s", "patrocinadorId": "%s", "matricula": "%s", "situacao": "%s",
                 "dataInscricao": "%s"}
                """.formatted(plano, patrocinador, matricula, situacao, data));
    }

    private int totalDaPesquisa(String corpo) {
        MvcTestResult resultado = chamar("atendente", HttpMethod.POST, "/api/participantes/pesquisa", corpo);
        assertThat(resultado).hasStatusOk();
        return JsonPath.<Integer>read(conteudo(resultado), "$.total");
    }

    private String criar(String caminho, String corpo) {
        MvcTestResult resultado = chamar("gestor", HttpMethod.POST, caminho, corpo);
        assertThat(resultado).hasStatus(201);
        return JsonPath.read(conteudo(resultado), "$.id");
    }

    private static String conteudo(MvcTestResult resultado) {
        try {
            return resultado.getResponse().getContentAsString();
        } catch (UnsupportedEncodingException excecao) {
            throw new IllegalStateException(excecao);
        }
    }

    private MvcTestResult chamar(String perfil, HttpMethod metodo, String caminho, String corpo) {
        var requisicao = mvc.method(metodo).uri(caminho)
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_" + perfil)));
        if (corpo != null) {
            requisicao = requisicao.contentType(MediaType.APPLICATION_JSON).content(corpo);
        }
        return requisicao.exchange();
    }
}
