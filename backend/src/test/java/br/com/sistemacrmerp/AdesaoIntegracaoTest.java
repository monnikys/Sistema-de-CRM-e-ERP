package br.com.sistemacrmerp;

import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercita o CRM de adesão: funil, contatos, proposta e a inscrição criada na aprovação.
 */
class AdesaoIntegracaoTest extends TesteIntegracao {

    private static final String OPORTUNIDADES = "/api/adesao/oportunidades";
    private static final LocalDate HOJE = LocalDate.now(ZoneId.of("America/Sao_Paulo"));

    private String cd;
    private String bd;
    private String patrocinador;

    @BeforeEach
    void prepararFundo() {
        limparBanco();
        patrocinador = criarPatrocinador();
        cd = criarPlano("2006.0002-22", "CD", "ATIVO", "null");
        bd = criarPlano("1990.0001-11", "BD", "ATIVO", "null");
        for (String plano : new String[] {cd, bd}) {
            vincular(plano, patrocinador, null);
            assertThat(chamar("gestor", HttpMethod.POST, "/api/planos/" + plano + "/regulamentos",
                    "{\"identificacao\": \"Regulamento de 1990\", \"inicioVigencia\": \"1990-01-01\"}")).hasStatus(201);
        }
    }

    @Test
    void acompanhaDoPrimeiroContatoAteAInscricao() {
        String id = criarOportunidade("Ana Souza", cd);
        assertThat(alterar(id, "/etapa", "\"etapa\": \"CONTATADA\"")).hasStatusOk();
        assertThat(proposta(id, CPF, "\"percentualContribuicao\": 5.5, \"regimeTributario\": \"REGRESSIVO\"")).hasStatus(201)
                .bodyJson().isLenientlyEqualTo("""
                        {"etapa": "EM_PROPOSTA", "propostas": [
                            {"cpf": "***.982.247-**", "situacao": "EM_PREENCHIMENTO", "percentualContribuicao": 5.5}]}
                        """);
        assertThat(jdbc.queryForObject("SELECT cpf_cifrado FROM proposta_adesao", String.class))
                .doesNotContain("52998224725");

        assertThat(enviar(id, HOJE, false)).as("sem entrega dos documentos").hasStatus(422);
        assertThat(enviar(id, HOJE.plusDays(1), true)).as("assinatura futura").hasStatus(422);
        assertThat(enviar(id, HOJE, true)).hasStatusOk().bodyJson()
                .extractingPath("$.propostas[0].regulamento").isEqualTo("Regulamento de 1990");
        assertThat(alterar(id, "", dados("Outro Nome", cd))).as("dados travados na análise").hasStatus(422);

        String aprovacao = "\"decisao\": \"APROVAR\", \"dataInscricao\": \"" + HOJE + "\"";
        assertThat(decidir("atendente", id, aprovacao)).as("perfil sem permissão").hasStatus(403);
        assertThat(decidir(usuario("atendente.teste", "gestor"), id, aprovacao)).as("quem enviou").hasStatus(422);
        assertThat(decidir("gestor", id, "\"decisao\": \"APROVAR\", \"dataInscricao\": \"" + HOJE.minusDays(1) + "\""))
                .as("inscrição anterior à assinatura").hasStatus(422);
        MvcTestResult aprovada = decidir("gestor", id, aprovacao);
        assertThat(aprovada).hasStatusOk().bodyJson().extractingPath("$.etapa").isEqualTo("ADERIU");

        String pessoa = ler(aprovada, "$.pessoaId");
        assertThat(chamar("gestor", HttpMethod.GET, "/api/participantes/" + pessoa, null)).bodyJson()
                .isLenientlyEqualTo("""
                        {"nome": "Ana Souza", "email": "pessoa@exemplo.com.br", "cpf": "***.982.247-**",
                         "inscricoes": [{"planoId": "%s", "matricula": "77", "situacao": "ATIVO"}]}
                        """.formatted(cd));
        assertThat(alterar(id, "/etapa", "\"etapa\": \"NOVA\"")).as("adesão concluída").hasStatus(422);
        assertThat(chamar("encarregado", HttpMethod.GET, "/api/privacidade/titulares/" + pessoa + "/relatorio", null))
                .bodyJson().isLenientlyEqualTo("""
                        {"adesoes": [{"plano": "Plano CD", "etapa": "ADERIU",
                            "propostas": [{"situacao": "APROVADA", "matricula": "77"}]}]}
                        """);
        assertThat(chamar("auditor", HttpMethod.GET, "/api/auditoria?titularId=" + id, null)).bodyJson()
                .extractingPath("$.itens[*].recurso").asArray().contains("proposta-adesao", "oportunidade");
    }

    @Test
    void devolveCorrigeERecusaProposta() {
        String id = criarOportunidade("Ana Souza", cd);
        assertThat(proposta(id, CPF, "\"percentualContribuicao\": 5")).hasStatus(201);
        assertThat(enviar(id, HOJE, true)).hasStatusOk();
        assertThat(decidir("gestor", id, "\"decisao\": \"DEVOLVER\"")).as("sem motivo").hasStatus(422);
        assertThat(decidir("gestor", id, "\"decisao\": \"DEVOLVER\", \"motivo\": \"Corrigir a matrícula\"")).hasStatusOk()
                .bodyJson().isLenientlyEqualTo("""
                        {"etapa": "EM_PROPOSTA",
                         "propostas": [{"situacao": "EM_PREENCHIMENTO", "motivo": "Corrigir a matrícula"}]}
                        """);

        assertThat(alterar(id, "/propostas/" + idProposta(id),
                "\"dataNascimento\": \"1990-01-01\", \"matricula\": \"88\"")).as("mantém o CPF gravado").hasStatusOk()
                .bodyJson().isLenientlyEqualTo("""
                        {"propostas": [{"cpf": "***.982.247-**", "matricula": "88"}]}
                        """);
        assertThat(enviar(id, HOJE, true)).hasStatusOk();
        assertThat(decidir("gestor", id, "\"decisao\": \"RECUSAR\", \"motivo\": \"Sem vínculo\"")).hasStatusOk()
                .bodyJson().extractingPath("$.etapa").isEqualTo("INTERESSADA");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM pessoa", Long.class)).isZero();
        assertThat(proposta(id, CPF, "\"percentualContribuicao\": 5")).as("nova tentativa").hasStatus(201);
    }

    @Test
    void aplicaAsRegrasDoPlanoEDaProposta() {
        assertThat(chamar("gestor", HttpMethod.POST, OPORTUNIDADES, "{%s}".formatted(dados("Ana", criarPlano(
                "1980.0003-33", "BD", "FECHADO_A_NOVAS_ADESOES", "\"2005-12-31\""))))).as("sem convênio").hasStatus(422);

        String id = criarOportunidade("Ana Souza", bd);
        assertThat(proposta(id, CPF, "\"regimeTributario\": \"REGRESSIVO\"")).as("regime em plano BD").hasStatus(422);
        assertThat(proposta(id, "529.982.247-26", "\"regimeTributario\": null")).as("CPF inválido").hasStatus(400);
        assertThat(proposta(id, null, "\"regimeTributario\": null")).as("sem CPF").hasStatus(422);
        assertThat(proposta(id, CPF, "\"regimeTributario\": null")).hasStatus(201);
        String repetida = criarOportunidade("Ana S.", bd);
        assertThat(proposta(repetida, CPF, "\"regimeTributario\": null")).as("CPF já em proposta").hasStatus(409);
        assertThat(alterar(id, "/etapa", "\"etapa\": \"PERDIDA\", \"motivo\": \"SEM_INTERESSE\""))
                .as("com proposta em andamento").hasStatus(422);
        assertThat(alterar(id, "/propostas/" + idProposta(id) + "/cancelamento", "\"motivo\": \"Desistiu\""))
                .hasStatusOk().bodyJson().extractingPath("$.etapa").isEqualTo("INTERESSADA");
        assertThat(proposta(repetida, CPF, "\"regimeTributario\": null")).as("depois do cancelamento").hasStatus(201);
    }

    @Test
    void aprovacaoAproveitaOCadastroExistenteEConfereONascimento() {
        String pessoa = criarParticipante();
        assertThat(inscrever(pessoa, bd, patrocinador, "77", "ATIVO", "2000-01-01")).hasStatus(201);
        String repetida = criarOportunidade("Ana Souza", bd);
        assertThat(proposta(repetida, CPF, "\"regimeTributario\": null")).as("já inscrita no BD").hasStatus(409);

        String id = criarOportunidade("Ana Souza", cd);
        assertThat(proposta(id, CPF, "\"percentualContribuicao\": 5")).hasStatus(201);
        assertThat(enviar(id, HOJE, true)).hasStatusOk();
        String aprovacao = "\"decisao\": \"APROVAR\", \"dataInscricao\": \"" + HOJE + "\"";
        assertThat(decidir("gestor", id, aprovacao)).hasStatus(422).bodyJson().extractingPath("$.detail").asString()
                .contains("outra data de nascimento");
        jdbc.update("UPDATE pessoa SET data_nascimento = '1990-01-01'");
        assertThat(decidir("gestor", id, aprovacao)).hasStatusOk().bodyJson().extractingPath("$.pessoaId").isEqualTo(pessoa);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM inscricao", Long.class)).isEqualTo(2);
    }

    @Test
    void organizaFunilAgendaEPerdas() {
        String ana = criarOportunidade("Ana Souza", cd);
        String bruno = criarOportunidade("Bruno Lima", bd);
        atividade(ana, HOJE.minusDays(2), false);
        atividade(bruno, HOJE.plusDays(2), false);
        assertThat(chamar("atendente", HttpMethod.POST, OPORTUNIDADES + "/" + ana + "/atividades",
                atividadeJson(HOJE.plusDays(1), true))).as("contato futuro já concluído").hasStatus(422);

        assertThat(chamar("atendente", HttpMethod.GET, "/api/adesao/agenda", null)).bodyJson().isLenientlyEqualTo("""
                {"total": 2, "itens": [{"nome": "Ana Souza", "atividade": {"atrasada": true}},
                                       {"nome": "Bruno Lima", "atividade": {"atrasada": false}}]}
                """);
        assertThat(chamar("gestor", HttpMethod.GET, "/api/adesao/agenda", null)).as("só as próprias")
                .bodyJson().extractingPath("$.total").isEqualTo(0);
        assertThat(chamar("gestor", HttpMethod.GET, "/api/adesao/agenda?somenteMinhas=false", null))
                .bodyJson().extractingPath("$.total").isEqualTo(2);

        String pendente = ler(chamar("atendente", HttpMethod.GET, OPORTUNIDADES + "/" + ana, null), "$.atividades[0].id");
        String conclusao = OPORTUNIDADES + "/" + ana + "/atividades/" + pendente + "/conclusao";
        assertThat(chamar("atendente", HttpMethod.PUT, conclusao, "{\"resultado\": \"Pediu simulação\"}")).hasStatusOk()
                .bodyJson().extractingPath("$.atividades[0].concluidaPor").isEqualTo("atendente.teste");
        assertThat(chamar("atendente", HttpMethod.PUT, conclusao, "{}")).as("já concluída").hasStatus(409);

        assertThat(alterar(bruno, "/etapa", "\"etapa\": \"PERDIDA\"")).as("sem motivo").hasStatus(422);
        assertThat(alterar(bruno, "/etapa", "\"etapa\": \"EM_PROPOSTA\"")).as("etapa automática").hasStatus(422);
        assertThat(alterar(bruno, "/etapa", "\"etapa\": \"PERDIDA\", \"motivo\": \"NAO_QUER_CONTATO\"")).hasStatusOk();
        assertThat(alterar(bruno, "/etapa", "\"etapa\": \"NOVA\"")).as("pediu para não ser contatado").hasStatus(422);
        assertThat(chamar("atendente", HttpMethod.POST, OPORTUNIDADES + "/" + bruno + "/atividades",
                atividadeJson(HOJE, false))).hasStatus(422);
        assertThat(chamar("atendente", HttpMethod.GET, "/api/adesao/agenda", null)).as("encerrada sai da agenda")
                .bodyJson().extractingPath("$.total").isEqualTo(0);

        assertThat(chamar("atendente", HttpMethod.GET, "/api/adesao/funil", null)).bodyJson().isLenientlyEqualTo("""
                {"perdidas": 1, "aderiram": 0, "motivos": {"NAO_QUER_CONTATO": 1},
                 "etapas": [{"etapa": "NOVA", "total": 1, "itens": [{"nome": "Ana Souza"}]},
                            {"etapa": "CONTATADA", "total": 0}, {"etapa": "INTERESSADA"}, {"etapa": "EM_PROPOSTA"}]}
                """);
        assertThat(chamar("atendente", HttpMethod.POST, OPORTUNIDADES + "/pesquisa", "{\"texto\": \"LIMA\"}"))
                .bodyJson().extractingPath("$.itens[*].nome").asArray().containsExactly("Bruno Lima");
        assertThat(chamar("atendente", HttpMethod.POST, OPORTUNIDADES + "/pesquisa", "{\"texto\": \"%\"}"))
                .as("curinga pesquisado como texto").bodyJson().extractingPath("$.total").isEqualTo(0);
    }

    @Test
    void respeitaPerfisEscopoEVersao() {
        String id = criarOportunidade("Ana Souza", cd);
        String noBd = criarOportunidade("Bruno Lima", bd);
        for (String perfil : new String[] {"rh-patrocinador", "auditor", "encarregado"}) {
            assertThat(chamar(perfil, HttpMethod.GET, "/api/adesao/funil", null)).as(perfil).hasStatus(403);
        }
        assertThat(chamar("administrador", HttpMethod.POST, "/api/autorizacoes",
                "{\"login\": \"restrito\", \"planoId\": \"" + cd + "\"}")).hasStatus(201);
        RequestPostProcessor restrito = usuario("restrito", "atendente");
        assertThat(chamar(restrito, HttpMethod.GET, OPORTUNIDADES + "/" + id, null)).hasStatusOk();
        assertThat(chamar(restrito, HttpMethod.GET, OPORTUNIDADES + "/" + noBd, null)).hasStatus(404);
        assertThat(chamar(restrito, HttpMethod.POST, OPORTUNIDADES + "/pesquisa", "{}"))
                .bodyJson().extractingPath("$.itens[*].nome").asArray().containsExactly("Ana Souza");
        assertThat(chamar(restrito, HttpMethod.POST, OPORTUNIDADES, "{" + dados("Carla", bd) + "}")).hasStatus(403);
        atividade(noBd, HOJE, false);
        assertThat(chamar(restrito, HttpMethod.GET, "/api/adesao/agenda?somenteMinhas=false", null))
                .bodyJson().extractingPath("$.total").isEqualTo(0);

        long lida = versao(id);
        assertThat(alterar(id, "/etapa", "\"etapa\": \"CONTATADA\"")).hasStatusOk()
                .bodyJson().extractingPath("$.versao").isEqualTo((int) lida + 1);
        assertThat(chamar("atendente", HttpMethod.PUT, OPORTUNIDADES + "/" + id + "/etapa",
                "{\"etapa\": \"NOVA\", \"versao\": " + lida + "}")).as("versão desatualizada").hasStatus(409);
    }

    private String criarOportunidade(String nome, String plano) {
        MvcTestResult resultado = chamar("atendente", HttpMethod.POST, OPORTUNIDADES, "{" + dados(nome, plano) + "}");
        assertThat(resultado).hasStatus(201);
        return ler(resultado, "$.id");
    }

    private String dados(String nome, String plano) {
        return """
                "nome": "%s", "email": "pessoa@exemplo.com.br", "planoId": "%s", "patrocinadorId": "%s",
                "origem": "INDICACAO_DO_PATROCINADOR"
                """.formatted(nome, plano, patrocinador);
    }

    /** Envia uma alteração como atendente, com a versão atual da oportunidade. */
    private MvcTestResult alterar(String id, String caminho, String campos) {
        return chamar("atendente", HttpMethod.PUT, OPORTUNIDADES + "/" + id + caminho,
                "{%s, \"versao\": %d}".formatted(campos, versao(id)));
    }

    private MvcTestResult proposta(String id, String cpf, String campos) {
        return chamar("atendente", HttpMethod.POST, OPORTUNIDADES + "/" + id + "/propostas", """
                {"cpf": %s, "dataNascimento": "1990-01-01", "matricula": "77", %s, "versao": %d}
                """.formatted(cpf == null ? "null" : "\"" + cpf + "\"", campos, versao(id)));
    }

    private MvcTestResult enviar(String id, LocalDate assinatura, boolean documentos) {
        return alterar(id, "/propostas/" + idProposta(id) + "/envio",
                "\"dataAssinatura\": \"%s\", \"documentosEntregues\": %s".formatted(assinatura, documentos));
    }

    private MvcTestResult decidir(String perfil, String id, String campos) {
        return decidir(usuario(perfil + ".teste", perfil), id, campos);
    }

    private MvcTestResult decidir(RequestPostProcessor usuario, String id, String campos) {
        return chamar(usuario, HttpMethod.PUT,
                OPORTUNIDADES + "/" + id + "/propostas/" + idProposta(id) + "/decisao",
                "{%s, \"versao\": %d}".formatted(campos, versao(id)));
    }

    private void atividade(String id, LocalDate data, boolean concluida) {
        assertThat(chamar("atendente", HttpMethod.POST, OPORTUNIDADES + "/" + id + "/atividades",
                atividadeJson(data, concluida))).hasStatus(201);
    }

    private static String atividadeJson(LocalDate data, boolean concluida) {
        return "{\"tipo\": \"LIGACAO\", \"descricao\": \"Explicar o plano\", \"data\": \"%s\", \"concluida\": %s}"
                .formatted(data, concluida);
    }

    private String idProposta(String oportunidade) {
        return jdbc.queryForObject("SELECT id FROM proposta_adesao WHERE oportunidade_id = CAST(? AS uuid)"
                + " ORDER BY numero DESC LIMIT 1", String.class, oportunidade);
    }

    private long versao(String id) {
        return jdbc.queryForObject("SELECT versao FROM oportunidade WHERE id = CAST(? AS uuid)", Long.class, id);
    }
}
