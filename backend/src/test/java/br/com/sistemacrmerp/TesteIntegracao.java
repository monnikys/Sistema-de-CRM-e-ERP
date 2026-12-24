package br.com.sistemacrmerp;

import java.io.UnsupportedEncodingException;

import com.jayway.jsonpath.JsonPath;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

/**
 * Base dos testes que exercitam a API completa com um PostgreSQL real, compartilhado entre as classes.
 */
@SpringBootTest
@AutoConfigureMockMvc
abstract class TesteIntegracao {

    protected static final String CPF = "529.982.247-25";
    protected static final String OUTRO_CPF = "111.444.777-35";

    @ServiceConnection
    static final PostgreSQLContainer BANCO = new PostgreSQLContainer("postgres:18-alpine");

    static {
        // Iniciado uma única vez; o Testcontainers o remove ao fim da execução.
        BANCO.start();
    }

    @Autowired
    protected MockMvcTester mvc;

    @Autowired
    protected JdbcTemplate jdbc;

    /** Apaga os cadastros. A trilha de auditoria não pode ser apagada; os testes usam o último registro. */
    protected void limparBanco() {
        jdbc.execute("TRUNCATE entidade, plano, regulamento, patrocinador, convenio_adesao, pessoa, inscricao, "
                + "autorizacao_acesso, tratamento_dados, pedido_titular, carga, carga_linha, "
                + "oportunidade, atividade, proposta_adesao, atendimento, andamento_atendimento, "
                + "regra_cobranca, cobranca_programada, cobranca, recebimento, andamento_cobranca");
    }

    protected MvcTestResult chamar(String perfil, HttpMethod metodo, String caminho, String corpo) {
        return chamar(usuario(perfil + ".teste", perfil), metodo, caminho, corpo);
    }

    protected MvcTestResult chamar(RequestPostProcessor usuario, HttpMethod metodo, String caminho, String corpo) {
        var requisicao = mvc.method(metodo).uri(caminho).with(usuario);
        if (corpo != null) {
            requisicao = requisicao.contentType(MediaType.APPLICATION_JSON).content(corpo);
        }
        return requisicao.exchange();
    }

    protected static RequestPostProcessor usuario(String login, String... perfis) {
        SimpleGrantedAuthority[] autoridades = new SimpleGrantedAuthority[perfis.length];
        for (int i = 0; i < perfis.length; i++) {
            autoridades[i] = new SimpleGrantedAuthority("ROLE_" + perfis[i]);
        }
        return jwt().jwt(token -> token.subject(login).claim("preferred_username", login)).authorities(autoridades);
    }

    protected String criar(String caminho, String corpo) {
        MvcTestResult resultado = chamar("gestor", HttpMethod.POST, caminho, corpo);
        assertThat(resultado).hasStatus(201);
        return ler(resultado, "$.id");
    }

    protected String criarPatrocinador() {
        return criarPatrocinador("12.ABC.345/01DE-35", "Empresa Exemplo");
    }

    protected String criarPatrocinador(String cnpj, String razaoSocial) {
        return criar("/api/patrocinadores", """
                {"cnpj": "%s", "razaoSocial": "%s", "tipo": "PATROCINADOR"}
                """.formatted(cnpj, razaoSocial));
    }

    protected String criarPlano(String cnpb, String modalidade, String situacao, String fechamento) {
        return criar("/api/planos", planoJson(cnpb, modalidade, situacao, fechamento));
    }

    protected static String planoJson(String cnpb, String modalidade, String situacao, String fechamento) {
        return """
                {"cnpb": "%s", "nome": "Plano %2$s", "modalidade": "%2$s", "situacao": "%3$s",
                 "dataInicio": "1990-01-01", "dataFechamento": %4$s, "versao": 0}
                """.formatted(cnpb, modalidade, situacao, fechamento);
    }

    protected void vincular(String plano, String patrocinador, String fim) {
        assertThat(chamar("gestor", HttpMethod.POST, "/api/planos/" + plano + "/convenios", """
                {"patrocinadorId": "%s", "dataInicio": "1990-01-01", "dataFim": %s}
                """.formatted(patrocinador, fim == null ? "null" : "\"" + fim + "\""))).hasStatus(201);
    }

    protected String criarParticipante() {
        return criarParticipante(CPF, "Ana Souza");
    }

    protected String criarParticipante(String cpf, String nome) {
        return criar("/api/participantes", """
                {"cpf": "%s", "nome": "%s", "dataNascimento": "1970-05-10"}
                """.formatted(cpf, nome));
    }

    protected MvcTestResult inscrever(String pessoa, String plano, String patrocinador, String matricula,
            String situacao, String data) {
        return chamar("gestor", HttpMethod.POST, "/api/participantes/" + pessoa + "/inscricoes",
                inscricaoJson(plano, patrocinador, matricula, situacao, data));
    }

    protected static String inscricaoJson(String plano, String patrocinador, String matricula, String situacao,
            String data) {
        return """
                {"planoId": "%s", "patrocinadorId": "%s", "matricula": "%s", "situacao": "%s",
                 "dataInscricao": "%s"}
                """.formatted(plano, patrocinador, matricula, situacao, data);
    }

    protected static <T> T ler(MvcTestResult resultado, String expressao) {
        return JsonPath.read(conteudo(resultado), expressao);
    }

    protected static String conteudo(MvcTestResult resultado) {
        try {
            return resultado.getResponse().getContentAsString();
        } catch (UnsupportedEncodingException excecao) {
            throw new IllegalStateException(excecao);
        }
    }
}
