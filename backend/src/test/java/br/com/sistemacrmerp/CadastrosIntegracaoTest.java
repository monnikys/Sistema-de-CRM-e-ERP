package br.com.sistemacrmerp;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Exercita os cadastros pela API, com um PostgreSQL real: um fundo fictício com um plano BD e
 * um CD, regras de vigência e de inscrição, e permissões por perfil.
 */
class CadastrosIntegracaoTest extends TesteIntegracao {

    @BeforeEach
    void prepararBanco() {
        limparBanco();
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
    void erroDeDuplicidadeNoBancoNaoExpoeValores() {
        criarParticipante();
        String indice = jdbc.queryForObject("SELECT cpf_indice FROM pessoa", String.class);
        assertThatExceptionOfType(DataIntegrityViolationException.class).isThrownBy(() -> jdbc.update("""
                INSERT INTO pessoa (id, cpf_cifrado, cpf_indice, nome, data_nascimento, versao)
                VALUES (?, 'x', ?, 'Outra', DATE '1980-01-01', 0)
                """, UUID.randomUUID(), indice))
                .satisfies(excecao -> assertThat(excecao.getMostSpecificCause().getMessage())
                        .doesNotContain(indice));
    }

    @Test
    void cifraCpfEDadosBancariosNoBancoEMascaraNaApi() {
        String pessoa = criarParticipante();
        String corpo = "{\"banco\": \"001\", \"agencia\": \"1234-5\", \"conta\": \"98765-X\", \"versao\": 0}";
        String caminho = "/api/participantes/" + pessoa;
        assertThat(chamar("atendente", HttpMethod.PUT, caminho + "/dados-bancarios", corpo)).hasStatus(403);
        assertThat(chamar("gestor", HttpMethod.PUT, caminho + "/dados-bancarios", corpo)).hasStatusOk();

        assertThat(chamar("atendente", HttpMethod.GET, caminho, null)).bodyJson().isLenientlyEqualTo("""
                {"cpf": "***.982.247-**",
                 "dadosBancarios": {"banco": "001", "agencia": "****-5", "conta": "*****-X"}}
                """);
        String linha = jdbc.queryForObject("SELECT row_to_json(p)::text FROM pessoa p", String.class);
        assertThat(linha).contains("teste1:").doesNotContain("52998224725", "1234-5", "98765");
    }

    private static String patrocinadorJson(String razaoSocial, int versao) {
        return """
                {"cnpj": "12.ABC.345/01DE-35", "razaoSocial": "%s", "tipo": "PATROCINADOR", "versao": %d}
                """.formatted(razaoSocial, versao);
    }

    private MvcTestResult regulamento(String caminho, String identificacao, String inicio) {
        return chamar("gestor", HttpMethod.POST, caminho, """
                {"identificacao": "%s", "inicioVigencia": "%s"}
                """.formatted(identificacao, inicio));
    }

    private int totalDaPesquisa(String corpo) {
        MvcTestResult resultado = chamar("atendente", HttpMethod.POST, "/api/participantes/pesquisa", corpo);
        assertThat(resultado).hasStatusOk();
        return ler(resultado, "$.total");
    }
}
