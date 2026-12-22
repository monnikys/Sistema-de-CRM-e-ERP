package br.com.sistemacrmerp;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpMethod;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Confere o que é registrado na trilha de auditoria, quem pode consultá-la e que ela não muda.
 */
class AuditoriaIntegracaoTest extends TesteIntegracao {

    @BeforeEach
    void prepararBanco() {
        limparBanco();
    }

    @Test
    void registraConsultasEAlteracoesDeParticipanteSemValoresPessoais() {
        String pessoa = criarParticipante();
        chamar("atendente", HttpMethod.POST, "/api/participantes/pesquisa", "{\"texto\": \"" + CPF + "\"}");
        chamar("atendente", HttpMethod.GET, "/api/participantes/" + pessoa, null);
        chamar("gestor", HttpMethod.PUT, "/api/participantes/" + pessoa, """
                {"nome": "Ana Lima", "dataNascimento": "1970-05-10", "versao": 0}
                """);

        var trilha = chamar("auditor", HttpMethod.GET, "/api/auditoria?titularId=" + pessoa, null);
        assertThat(trilha).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                {"total": 4, "itens": [
                    {"usuario": "gestor.teste", "acao": "ALTERACAO", "detalhes": {"campos": ["nome"]}},
                    {"usuario": "atendente.teste", "acao": "CONSULTA", "recurso": "participante"},
                    {"usuario": "atendente.teste", "acao": "CONSULTA", "origem": "127.0.0.1",
                     "detalhes": {"pesquisa": "cpf", "total": 1}},
                    {"usuario": "gestor.teste", "acao": "INCLUSAO"}]}
                """);
        assertThat(conteudo(trilha)).doesNotContain("Ana", "52998224725", CPF);
    }

    @Test
    void registraValoresAnterioresENovosDaEstrutura() {
        String plano = criarPlano("1990.0001-11", "BD", "ATIVO", "null");
        chamar("gestor", HttpMethod.PUT, "/api/planos/" + plano,
                planoJson("1990.0001-11", "CV", "ATIVO", "null"));

        assertThat(chamar("auditor", HttpMethod.GET, "/api/auditoria?acao=ALTERACAO&usuario=gestor.teste", null))
                .hasStatusOk().bodyJson().extractingPath("$.itens[0].detalhes.campos.modalidade")
                .asMap().containsEntry("antes", "BD").containsEntry("depois", "CV");
    }

    @Test
    void operacaoDesfeitaNaoDeixaRegistro() {
        criarParticipante();
        long antes = quantidade();
        assertThat(chamar("gestor", HttpMethod.POST, "/api/participantes", """
                {"cpf": "%s", "nome": "Outra", "dataNascimento": "1970-05-10"}
                """.formatted(CPF))).hasStatus(409);
        assertThat(quantidade()).isEqualTo(antes);
    }

    @Test
    void trilhaNaoPodeSerAlteradaNemApagada() {
        criarPatrocinador();
        for (String comando : new String[] {"UPDATE registro_auditoria SET usuario = 'x'",
                "DELETE FROM registro_auditoria", "TRUNCATE registro_auditoria"}) {
            assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> jdbc.execute(comando))
                    .withMessageContaining("não pode ser alterada");
        }
    }

    @Test
    void somenteAuditorEAdministradorConsultamATrilha() {
        assertThat(chamar("administrador", HttpMethod.GET, "/api/auditoria", null)).hasStatusOk();
        assertThat(chamar("gestor", HttpMethod.GET, "/api/auditoria", null)).hasStatus(403);
        assertThat(chamar("auditor", HttpMethod.POST, "/api/participantes/pesquisa", "{}")).hasStatus(403);
    }

    private long quantidade() {
        return jdbc.queryForObject("SELECT count(*) FROM registro_auditoria", Long.class);
    }
}
