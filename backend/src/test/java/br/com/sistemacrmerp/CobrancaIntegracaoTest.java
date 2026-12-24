package br.com.sistemacrmerp;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Exercita a cobrança: regra do plano, geração mensal, recebimentos, inadimplência e restrições de acesso.
 */
class CobrancaIntegracaoTest extends TesteIntegracao {

    private static final String COBRANCAS = "/api/cobrancas";
    private static final LocalDate HOJE = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
    private static final YearMonth MES = YearMonth.from(HOJE);
    private static final String COMPOSICAO = """
            {"contribuicaoParticipante": 400, "contribuicaoPatronal": 400, "contribuicaoExtraordinaria": 150,
             "custeioAdministrativo": 50}""";

    private String cd;
    private String bd;
    private String patrocinador;
    private String ana;

    @BeforeEach
    void prepararFundo() {
        limparBanco();
        patrocinador = criarPatrocinador();
        cd = criarPlano("2006.0002-22", "CD", "ATIVO", "null");
        bd = criarPlano("1990.0001-11", "BD", "ATIVO", "null");
        vincular(cd, patrocinador, null);
        vincular(bd, patrocinador, null);
        ana = criarParticipante();
        assertThat(inscrever(ana, cd, patrocinador, "77", "AUTOPATROCINADO", "2010-01-01")).hasStatus(201);
        assertThat(definirRegra(cd, null)).hasStatusOk();
    }

    @Test
    void geraUmaVezPorCompetenciaEIgnoraDesligados() {
        String rui = criarParticipante(OUTRO_CPF, "Rui Dias");
        assertThat(inscrever(rui, cd, patrocinador, "88", "BPD", "2010-01-01")).hasStatus(201);
        assertThat(programar(ana, "null")).hasStatus(201).bodyJson().extractingPath("$.valor").isEqualTo(1000);
        assertThat(programar(ana, "null")).as("repetida").hasStatus(409);
        assertThat(programar(rui, "null")).hasStatus(201);
        jdbc.update("UPDATE inscricao SET situacao = 'DESLIGADO' WHERE pessoa_id = ?::uuid", rui);

        // A competência do mês seguinte vence sempre no futuro.
        assertThat(gerar(cd, MES.plusMonths(1), true)).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                {"simulada": true, "quantidade": 1, "valor": 1000.00, "existentes": 0, "semInscricao": 1}
                """);
        assertThat(pesquisar("{}")).bodyJson().extractingPath("$.total").isEqualTo(0);
        assertThat(gerar(cd, MES.plusMonths(1), false)).hasStatusOk().bodyJson()
                .extractingPath("$.quantidade").isEqualTo(1);
        MvcTestResult lista = pesquisar("{\"competencia\": \"" + MES.plusMonths(1) + "\"}");
        assertThat(lista).bodyJson().isLenientlyEqualTo("""
                {"total": 1, "itens": [{"nome": "Ana Souza", "plano": "Plano CD", "situacao": "ABERTA",
                  "vencida": false, "vencimento": "%s", "saldo": 1000.0}]}
                """.formatted(MES.plusMonths(2).atDay(10)));

        // Cancelada, ela não volta em uma nova geração.
        String id = ler(lista, "$.itens[0].id");
        assertThat(alterar(id, "cancelamento", "\"motivo\": \"Valor errado\"")).hasStatusOk();
        assertThat(gerar(cd, MES.plusMonths(1), false)).bodyJson().isLenientlyEqualTo("""
                {"quantidade": 0, "existentes": 1}
                """);

        assertThat(gerar(cd, MES.plusMonths(2), true)).as("competência distante").hasStatus(422);
        assertThat(gerar(cd, MES.minusMonths(3), true)).as("vencimento passado").hasStatus(422);
        assertThat(gerar(bd, MES, true)).as("plano sem regra").hasStatus(422);
    }

    @Test
    void respeitaOPeriodoProgramado() {
        MvcTestResult criada = programar(ana, "\"" + MES + "\"");
        assertThat(criada).hasStatus(201);
        assertThat(gerar(cd, MES.plusMonths(1), true)).bodyJson().extractingPath("$.quantidade").isEqualTo(0);
        String id = ler(criada, "$.id");
        assertThat(chamar("gestor", HttpMethod.PUT, COBRANCAS + "/programadas/" + id,
                programadaJson(ana, "null", 7))).as("versão antiga").hasStatus(409);
        assertThat(chamar("gestor", HttpMethod.PUT, COBRANCAS + "/programadas/" + id,
                programadaJson(ana, "null", 0))).hasStatusOk();
        assertThat(gerar(cd, MES.plusMonths(1), true)).bodyJson().extractingPath("$.quantidade").isEqualTo(1);
    }

    @Test
    void recebeComEncargosEstornaEQuita() {
        LocalDate vencimento = HOJE.minusDays(30);
        String id = ler(criar(ana, vencimento), "$.id");
        String pagamento = "\"data\": \"%s\", \"valor\": %s, \"meio\": \"PIX\", \"identificacao\": \"E1\"";
        assertThat(buscar(id)).bodyJson().isLenientlyEqualTo("""
                {"vencida": true, "devido": {"principal": 1000.0, "multa": 20.0, "juros": 10.0, "total": 1030.0}}
                """);
        assertThat(receber(id, pagamento.formatted(HOJE.plusDays(1), 10))).as("data futura").hasStatus(422);
        assertThat(receber(id, pagamento.formatted(vencimento.minusDays(1), 10))).as("antes do vencimento")
                .hasStatus(422);
        MvcTestResult excedente = receber(id, pagamento.formatted(HOJE, "1030.01"));
        assertThat(excedente).hasStatus(422).bodyJson().extractingPath("$.detail").asString().contains("R$ 1.030,00");

        MvcTestResult parcial = receber(id, pagamento.formatted(HOJE, "530"));
        assertThat(parcial).hasStatus(201).bodyJson().isLenientlyEqualTo("""
                {"situacao": "ABERTA", "devido": {"principal": 500.0, "multa": 0.0, "juros": 0.0},
                 "recebimentos": [{"principal": 500.0, "multa": 20.0, "juros": 10.0, "estornado": false}]}
                """);
        assertThat(receber(id, pagamento.formatted(HOJE, "500"))).as("documento repetido").hasStatus(409);
        assertThat(alterar(id, "cancelamento", "\"motivo\": \"x\"")).as("com recebimento").hasStatus(422);
        assertThat(alterar(id, "atualizacao", "\"valor\": 5, \"motivo\": \"x\"")).as("com recebimento").hasStatus(422);

        String recebimento = ler(parcial, "$.recebimentos[0].id");
        assertThat(alterar(id, "recebimentos/" + recebimento + "/estorno", "\"motivo\": \"Conta errada\""))
                .hasStatusOk().bodyJson().isLenientlyEqualTo("""
                        {"devido": {"total": 1030.0}, "recebimentos": [{"estornado": true, "principal": null}]}
                        """);
        assertThat(alterar(id, "recebimentos/" + recebimento + "/estorno", "\"motivo\": \"De novo\"")).hasStatus(404);
        assertThat(receber(id, pagamento.formatted(HOJE, "1030"))).hasStatus(201).bodyJson().isLenientlyEqualTo("""
                {"situacao": "PAGA", "dataQuitacao": "%s", "devido": null, "vencida": false}
                """.formatted(HOJE));
        assertThat(chamar("gestor", HttpMethod.GET, COBRANCAS + "/painel", null)).bodyJson()
                .extractingPath("$.recebidoNoMes").isEqualTo(1030.0);
        assertThat(chamar("encarregado", HttpMethod.GET, "/api/privacidade/titulares/" + ana + "/relatorio", null))
                .bodyJson().extractingPath("$.cobrancas.cobrancas[0].recebimentos").asArray().hasSize(2);
    }

    @Test
    void acompanhaAInadimplenciaAteANotificacao() {
        String antiga = ler(criar(ana, HOJE.minusDays(100)), "$.id");
        criar(ana, HOJE.minusDays(20));
        criar(ana, HOJE.plusDays(5));
        assertThat(criar(null, HOJE.minusDays(45))).hasStatus(201).bodyJson().isLenientlyEqualTo("""
                {"nome": "Empresa Exemplo", "pessoaId": null}
                """);

        assertThat(chamar("atendente", HttpMethod.GET, COBRANCAS + "/painel", null)).bodyJson().isLenientlyEqualTo("""
                {"aVencer": {"quantidade": 1, "saldo": 1000.0}, "vencidas": {"quantidade": 3, "saldo": 3000.0},
                 "ate30Dias": {"quantidade": 1}, "ate60Dias": {"quantidade": 1}, "ate90Dias": {"quantidade": 0},
                 "acima90Dias": {"quantidade": 1}, "aNotificar": 2, "recebidoNoMes": 0}
                """);
        assertThat(pesquisar("{\"somenteANotificar\": true}")).bodyJson().extractingPath("$.itens[*].id").asArray()
                .hasSize(2).startsWith(antiga);

        String notificacao = "\"data\": \"%s\", \"descricao\": \"Carta com aviso de recebimento\"";
        assertThat(alterar(antiga, "notificacao", notificacao.formatted(HOJE.minusDays(101)))).as("antes do atraso")
                .hasStatus(422);
        assertThat(alterar(antiga, "notificacao", notificacao.formatted(HOJE.minusDays(31)))).hasStatusOk().bodyJson()
                .extractingPath("$.regularizarAte").isEqualTo(HOJE.minusDays(1).toString());
        assertThat(alterar(antiga, "atualizacao", "\"valor\": 100, \"motivo\": \"Variação da cota\"")).hasStatusOk()
                .bodyJson().extractingPath("$.devido.multa").isEqualTo(22.0);
        assertThat(chamar("atendente", HttpMethod.POST, COBRANCAS + "/" + antiga + "/contatos",
                "{\"descricao\": \"Prometeu pagar\"}")).hasStatus(201).bodyJson()
                .extractingPath("$.andamentos[*].tipo").asArray()
                .containsExactly("NOTIFICACAO", "ATUALIZACAO", "CONTATO");

        assertThat(chamar("atendente", HttpMethod.GET, COBRANCAS + "/inadimplencia", null)).bodyJson()
                .isLenientlyEqualTo("""
                        {"total": 2, "itens": [
                          {"nome": "Ana Souza", "quantidade": 2, "saldo": 2100.0, "vencidaDesde": "%s",
                           "semNotificacao": 1, "regularizacaoVencida": 1},
                          {"nome": "Empresa Exemplo", "pessoaId": null, "quantidade": 1}]}
                        """.formatted(HOJE.minusDays(100)));
        assertThat(chamar("auditor", HttpMethod.GET, "/api/auditoria?titularId=" + ana, null)).bodyJson()
                .extractingPath("$.itens[*].recurso").asArray().contains("inadimplencia", "cobranca");
    }

    @Test
    void mantemAsCondicoesDaEmissao() {
        String id = ler(criar(ana, HOJE.minusDays(30)), "$.id");
        assertThat(definirRegra(cd, null)).as("sem versão").hasStatus(409);
        assertThat(chamar("gestor", HttpMethod.PUT, COBRANCAS + "/regras/" + cd, regraJson("10", "3", 0L)))
                .hasStatusOk().bodyJson().extractingPath("$.versao").isEqualTo(1);
        assertThat(buscar(id)).bodyJson().extractingPath("$.devido.total").isEqualTo(1030.0);
        assertThat(chamar("gestor", HttpMethod.PUT, COBRANCAS + "/regras/" + cd, regraJson("20.01", "3", 1L)))
                .hasStatus(400).bodyJson().extractingPath("$.campos.multaPercentual").isNotNull();
    }

    @Test
    void recusaDadosIncoerentes() {
        assertThat(chamar("gestor", HttpMethod.POST, COBRANCAS, cobrancaJson(ana, bd, HOJE))).as("não inscrita no BD")
                .hasStatus(422);
        assertThat(chamar("gestor", HttpMethod.POST, COBRANCAS, cobrancaJson(ana, cd, HOJE)
                .replaceAll("(400|150|50)\\b", "0"))).as("sem valor").hasStatus(422);
        assertThat(chamar("gestor", HttpMethod.POST, COBRANCAS, cobrancaJson(ana, cd, HOJE)
                .replace("\"contribuicaoPatronal\": 400", "\"contribuicaoPatronal\": -1"))).as("negativo")
                .hasStatus(400);
        String outro = criarPatrocinador("11.444.777/0001-61", "Outra Empresa");
        assertThat(chamar("gestor", HttpMethod.POST, COBRANCAS, cobrancaJson(null, cd, HOJE)
                .replace(patrocinador, outro))).as("sem convênio").hasStatus(422);
    }

    @Test
    void respeitaPerfisEEscopo() {
        String id = ler(criar(ana, HOJE.minusDays(30)), "$.id");
        for (String perfil : new String[] {"rh-patrocinador", "auditor", "encarregado"}) {
            assertThat(chamar(perfil, HttpMethod.GET, COBRANCAS + "/" + id, null)).as(perfil).hasStatus(403);
        }
        assertThat(chamar("atendente", HttpMethod.POST, COBRANCAS, cobrancaJson(ana, cd, HOJE))).hasStatus(403);
        assertThat(chamar("atendente", HttpMethod.POST, COBRANCAS + "/" + id + "/recebimentos", "{}")).hasStatus(403);
        assertThat(chamar("atendente", HttpMethod.POST, COBRANCAS + "/geracao", "{}")).hasStatus(403);

        jdbc.update("INSERT INTO autorizacao_acesso (id, login, plano_id) "
                + "VALUES (gen_random_uuid(), 'restrito', ?::uuid)", bd);
        RequestPostProcessor restrito = usuario("restrito", "gestor");
        assertThat(chamar(restrito, HttpMethod.GET, COBRANCAS + "/" + id, null)).hasStatus(404);
        assertThat(chamar(restrito, HttpMethod.GET, COBRANCAS + "/pessoas/" + ana, null)).hasStatus(404);
        assertThat(chamar(restrito, HttpMethod.GET, COBRANCAS + "/inadimplencia", null)).bodyJson()
                .extractingPath("$.total").isEqualTo(0);
        assertThat(chamar(restrito, HttpMethod.GET, COBRANCAS + "/painel", null)).bodyJson()
                .extractingPath("$.vencidas.quantidade").isEqualTo(0);
        assertThat(chamar(restrito, HttpMethod.POST, COBRANCAS + "/pesquisa", "{}")).bodyJson()
                .extractingPath("$.total").isEqualTo(0);
        assertThat(chamar(restrito, HttpMethod.POST, COBRANCAS, cobrancaJson(ana, cd, HOJE))).hasStatus(403);
        assertThat(chamar(restrito, HttpMethod.POST, COBRANCAS + "/geracao",
                "{\"planoId\": \"" + bd + "\", \"competencia\": \"" + MES + "\", \"simular\": true}")).hasStatus(403);
        assertThat(chamar(restrito, HttpMethod.PUT, COBRANCAS + "/regras/" + bd, regraJson("2", "1", null)))
                .hasStatus(403);
    }

    @Test
    void oBancoRecusaSaldoIncoerente() {
        criar(ana, HOJE.minusDays(30));
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() ->
                jdbc.update("UPDATE cobranca SET saldo = 0"));
    }

    private MvcTestResult definirRegra(String plano, Long versao) {
        return chamar("gestor", HttpMethod.PUT, COBRANCAS + "/regras/" + plano, regraJson("2", "1", versao));
    }

    private static String regraJson(String multa, String juros, Long versao) {
        return """
                {"diaVencimento": 10, "mesSeguinte": true, "multaPercentual": %s, "jurosMensal": %s,
                 "diasNotificacao": 30, "diasRegularizacao": 30, "versao": %s}
                """.formatted(multa, juros, versao);
    }

    private MvcTestResult programar(String pessoa, String fim) {
        return chamar("gestor", HttpMethod.POST, COBRANCAS + "/programadas", programadaJson(pessoa, fim, 0));
    }

    private String programadaJson(String pessoa, String fim, int versao) {
        return """
                {"pessoaId": "%s", "planoId": "%s", "patrocinadorId": "%s", "composicao": %s, "inicio": "%s",
                 "fim": %s, "versao": %d}
                """.formatted(pessoa, cd, patrocinador, COMPOSICAO, MES, fim, versao);
    }

    private MvcTestResult gerar(String plano, YearMonth competencia, boolean simular) {
        return chamar("gestor", HttpMethod.POST, COBRANCAS + "/geracao", """
                {"planoId": "%s", "competencia": "%s", "simular": %s}
                """.formatted(plano, competencia, simular));
    }

    private MvcTestResult criar(String pessoa, LocalDate vencimento) {
        return chamar("gestor", HttpMethod.POST, COBRANCAS, cobrancaJson(pessoa, cd, vencimento));
    }

    private String cobrancaJson(String pessoa, String plano, LocalDate vencimento) {
        return """
                {"pessoaId": %s, "planoId": "%s", "patrocinadorId": "%s", "competencia": "%s", "composicao": %s,
                 "vencimento": "%s"}
                """.formatted(pessoa == null ? "null" : "\"" + pessoa + "\"", plano, patrocinador,
                YearMonth.from(vencimento), COMPOSICAO, vencimento);
    }

    private MvcTestResult buscar(String id) {
        return chamar("gestor", HttpMethod.GET, COBRANCAS + "/" + id, null);
    }

    private MvcTestResult pesquisar(String corpo) {
        return chamar("atendente", HttpMethod.POST, COBRANCAS + "/pesquisa", corpo);
    }

    private MvcTestResult receber(String id, String campos) {
        return chamar("gestor", HttpMethod.POST, COBRANCAS + "/" + id + "/recebimentos", comVersao(id, campos));
    }

    private MvcTestResult alterar(String id, String acao, String campos) {
        return chamar("gestor", HttpMethod.PUT, COBRANCAS + "/" + id + "/" + acao, comVersao(id, campos));
    }

    private String comVersao(String id, String campos) {
        int versao = ler(buscar(id), "$.versao");
        return "{" + campos + ", \"versao\": " + versao + "}";
    }
}
