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
 * Exercita o atendimento: protocolo, prazo, histórico, conclusão, reabertura e restrições de acesso.
 */
class AtendimentoIntegracaoTest extends TesteIntegracao {

    private static final String ATENDIMENTOS = "/api/atendimentos";
    private static final LocalDate HOJE = LocalDate.now(ZoneId.of("America/Sao_Paulo"));

    private String cd;
    private String bd;
    private String patrocinador;
    private String ana;
    private String curto;
    private String longo;

    @BeforeEach
    void prepararFundo() {
        limparBanco();
        jdbc.update("DELETE FROM assunto_atendimento WHERE nome LIKE 'Teste%'");
        patrocinador = criarPatrocinador();
        cd = criarPlano("2006.0002-22", "CD", "ATIVO", "null");
        bd = criarPlano("1990.0001-11", "BD", "ATIVO", "null");
        vincular(cd, patrocinador, null);
        vincular(bd, patrocinador, null);
        ana = criarParticipante();
        assertThat(inscrever(ana, cd, patrocinador, "77", "ATIVO", "2010-01-01")).hasStatus(201);
        curto = criarAssunto("Teste curto", 5);
        longo = criarAssunto("Teste longo", 60);
    }

    @Test
    void acompanhaDoRegistroARespostaEReabre() {
        MvcTestResult registro = registrar(daAna(cd, "SOLICITACAO", curto, HOJE.minusDays(1)));
        assertThat(registro).hasStatus(201).bodyJson().isLenientlyEqualTo("""
                {"nome": "Ana Souza", "plano": "Plano CD", "situacao": "ABERTO", "responsavel": "atendente.teste",
                 "prazo": "%s", "atrasado": false, "limitePrazo": null, "andamentos": []}
                """.formatted(HOJE.plusDays(4)));
        String id = ler(registro, "$.id");
        String protocolo = ler(registro, "$.protocolo");
        assertThat(protocolo).matches(HOJE.getYear() + "\\.[0-9]{6}");

        assertThat(chamar("atendente", HttpMethod.POST, ATENDIMENTOS + "/" + id + "/andamentos",
                "{\"contato\": true, \"descricao\": \"Pediu o documento\"}")).hasStatus(201);
        assertThat(alterar(id, "espera", "\"aguardando\": true, \"motivo\": \"Falta documento\"")).hasStatusOk()
                .bodyJson().extractingPath("$.situacao").isEqualTo("AGUARDANDO");
        assertThat(alterar(id, "espera", "\"aguardando\": true, \"motivo\": \"De novo\"")).hasStatus(422);
        assertThat(alterar(id, "espera", "\"aguardando\": false, \"motivo\": \"Documento recebido\"")).hasStatusOk();
        assertThat(alterar(id, "encaminhamento", "\"responsavel\": \"Gestor.Teste\", \"motivo\": \"Análise\""))
                .hasStatusOk().bodyJson().extractingPath("$.responsavel").isEqualTo("gestor.teste");
        assertThat(alterar(id, "conclusao", "\"resultado\": \"ATENDIDO\", \"resposta\": \" \"")).hasStatus(400);
        assertThat(alterar(id, "conclusao", "\"resultado\": \"ATENDIDO\", \"resposta\": \"Extrato enviado\""))
                .hasStatusOk().bodyJson().isLenientlyEqualTo("""
                        {"situacao": "CONCLUIDO", "resposta": "Extrato enviado", "dataConclusao": "%s"}
                        """.formatted(HOJE));
        assertThat(chamar("atendente", HttpMethod.POST, ATENDIMENTOS + "/" + id + "/andamentos",
                "{\"contato\": false, \"descricao\": \"Depois\"}")).as("já concluído").hasStatus(422);

        assertThat(alterar(id, "reabertura", "\"motivo\": \"Extrato incompleto\"")).hasStatusOk().bodyJson()
                .isLenientlyEqualTo("""
                        {"protocolo": "%s", "situacao": "ABERTO", "resposta": null, "prazo": "%s"}
                        """.formatted(protocolo, HOJE.plusDays(5)));
        assertThat(alterar(id, "reabertura", "\"motivo\": \"De novo\"")).hasStatus(422);
        assertThat(chamar("atendente", HttpMethod.GET, ATENDIMENTOS + "/" + id, null)).bodyJson()
                .extractingPath("$.andamentos[*].tipo").asArray().containsExactly("CONTATO", "ESPERA", "RETOMADA",
                        "ENCAMINHAMENTO", "CONCLUSAO", "REABERTURA");

        assertThat(chamar("encarregado", HttpMethod.GET, "/api/privacidade/titulares/" + ana + "/relatorio", null))
                .bodyJson().extractingPath("$.atendimentos[0].andamentos[4].descricao").isEqualTo("Extrato enviado");
        assertThat(chamar("auditor", HttpMethod.GET, "/api/auditoria?titularId=" + ana, null)).bodyJson()
                .extractingPath("$.itens[*].recurso").asArray().contains("atendimento");
    }

    @Test
    void limitaOPrazoDoPedidoDeInformacao() {
        MvcTestResult registro = registrar(daAna(cd, "INFORMACAO", longo, HOJE));
        String id = ler(registro, "$.id");
        assertThat(registro).bodyJson().isLenientlyEqualTo("""
                {"prazo": "%1$s", "limitePrazo": "%1$s"}
                """.formatted(HOJE.plusDays(30)));
        String prorrogado = "\"prazo\": \"" + HOJE.plusDays(31) + "\", \"motivo\": \"Volume\"";
        assertThat(alterar("gestor", id, "prazo", prorrogado)).as("acima do limite").hasStatus(422);
        assertThat(alterar(id, "classificacao", "\"tipo\": \"INFORMACAO\", \"assuntoId\": \"" + longo + "\""))
                .as("sem mudança").hasStatus(422);
        assertThat(alterar(id, "classificacao", "\"tipo\": \"RECLAMACAO\", \"assuntoId\": \"" + longo + "\""))
                .hasStatusOk().bodyJson().extractingPath("$.prazo").isEqualTo(HOJE.plusDays(60).toString());
        assertThat(alterar("atendente", id, "prazo", prorrogado)).as("perfil sem permissão").hasStatus(403);
        assertThat(alterar("gestor", id, "prazo", "\"prazo\": \"" + HOJE.minusDays(1) + "\", \"motivo\": \"x\""))
                .as("prazo passado").hasStatus(422);
        assertThat(alterar("gestor", id, "prazo", prorrogado)).hasStatusOk()
                .bodyJson().extractingPath("$.prazo").isEqualTo(HOJE.plusDays(31).toString());
    }

    @Test
    void registraQuemNaoTemCadastroEConcluiNoPrimeiroContato() {
        String semNome = """
                {"tipo": "ELOGIO", "canal": "TELEFONE", "assuntoId": "%s", "descricao": "Agradeceu",
                 "recebidoEm": "%s"%s}
                """;
        assertThat(registrar(semNome.formatted(curto, HOJE, ""))).as("sem pessoa").hasStatus(422);
        assertThat(registrar(semNome.formatted(curto, HOJE.plusDays(1), ", \"nome\": \"Rui\""))).as("data futura")
                .hasStatus(422);
        assertThat(registrar(semNome.formatted(curto, HOJE, ", \"nome\": \"Rui\", \"planoId\": \"" + cd + "\"")))
                .as("plano sem patrocinador").hasStatus(422);
        assertThat(registrar(semNome.formatted(curto, HOJE, ", \"nome\": \"Rui Dias\", \"resposta\": \"Registrado\"")))
                .hasStatus(201).bodyJson().isLenientlyEqualTo("""
                        {"nome": "Rui Dias", "pessoaId": null, "situacao": "CONCLUIDO", "resultado": "ATENDIDO",
                         "andamentos": [{"tipo": "CONCLUSAO"}]}
                        """);
        assertThat(registrar(daAna(bd, "SOLICITACAO", curto, HOJE))).as("não inscrita no BD").hasStatus(422);
    }

    @Test
    void pesquisaEResumeOsPrazos() {
        String atrasado = registrarId(daAna(cd, "SOLICITACAO", curto, HOJE.minusDays(6)));
        registrarId(daAna(cd, "RECLAMACAO", curto, HOJE.minusDays(5)));
        registrarId(daAna(cd, "RECLAMACAO", longo, HOJE));
        String foraDoPrazo = registrarId(daAna(cd, "SOLICITACAO", curto, HOJE.minusDays(10)));
        concluir(foraDoPrazo);
        concluir(registrarId(daAna(cd, "SOLICITACAO", curto, HOJE)));

        assertThat(chamar("gestor", HttpMethod.GET, ATENDIMENTOS + "/painel", null)).bodyJson().isLenientlyEqualTo("""
                {"pendentes": 3, "atrasados": 1, "vencemEmBreve": 1, "concluidos": 2, "concluidosNoPrazo": 1,
                 "assuntos": [{"assunto": "Teste curto", "pendentes": 2, "atrasados": 1, "vencemEmBreve": 1},
                              {"assunto": "Teste longo", "pendentes": 1, "atrasados": 0, "vencemEmBreve": 0}]}
                """);
        assertThat(pesquisar("{}")).bodyJson().extractingPath("$.itens[*].id").asArray().hasSize(3).startsWith(atrasado);
        assertThat(pesquisar("{\"somenteAtrasados\": true}")).bodyJson().extractingPath("$.itens[*].id").asArray()
                .containsExactly(atrasado);
        assertThat(pesquisar("{\"tipo\": \"RECLAMACAO\", \"assuntoId\": \"" + longo + "\"}")).bodyJson()
                .extractingPath("$.total").isEqualTo(1);
        assertThat(pesquisar("{\"situacao\": \"CONCLUIDO\", \"texto\": \"souza\"}")).bodyJson()
                .extractingPath("$.total").isEqualTo(2);
        assertThat(pesquisar("{\"texto\": \"%\"}")).as("curinga pesquisado como texto").bodyJson()
                .extractingPath("$.total").isEqualTo(0);
        String protocolo = jdbc.queryForObject("SELECT protocolo FROM atendimento WHERE id = CAST(? AS uuid)",
                String.class, foraDoPrazo);
        assertThat(pesquisar("{\"texto\": \"" + protocolo.replace(".", "") + "\"}")).as("concluído, pelo protocolo")
                .bodyJson().extractingPath("$.itens[*].id").asArray().containsExactly(foraDoPrazo);
        assertThat(chamar("gestor", HttpMethod.POST, ATENDIMENTOS + "/pesquisa", "{\"somenteMeus\": true}")).bodyJson()
                .extractingPath("$.total").isEqualTo(0);
        assertThat(chamar("atendente", HttpMethod.GET, ATENDIMENTOS + "/pessoas/" + ana, null)).bodyJson()
                .extractingPath("$.total").isEqualTo(5);
    }

    @Test
    void respeitaPerfisEscopoEVersao() {
        assertThat(inscrever(ana, bd, patrocinador, "78", "ATIVO", "2010-01-01")).hasStatus(201);
        String noCd = registrarId(daAna(cd, "SOLICITACAO", curto, HOJE));
        String noBd = registrarId(daAna(bd, "SOLICITACAO", curto, HOJE));
        String semPlano = registrarId(daAna(null, "SOLICITACAO", curto, HOJE));
        for (String perfil : new String[] {"rh-patrocinador", "auditor", "encarregado"}) {
            assertThat(chamar(perfil, HttpMethod.GET, ATENDIMENTOS + "/" + noCd, null)).as(perfil).hasStatus(403);
            assertThat(chamar(perfil, HttpMethod.GET, ATENDIMENTOS + "/assuntos", null)).as(perfil).hasStatus(403);
        }
        assertThat(chamar("administrador", HttpMethod.POST, "/api/autorizacoes",
                "{\"login\": \"restrito\", \"planoId\": \"" + cd + "\"}")).hasStatus(201);
        RequestPostProcessor restrito = usuario("restrito", "atendente");
        assertThat(chamar(restrito, HttpMethod.GET, ATENDIMENTOS + "/" + noCd, null)).hasStatusOk();
        assertThat(chamar(restrito, HttpMethod.GET, ATENDIMENTOS + "/" + noBd, null)).hasStatus(404);
        assertThat(chamar(restrito, HttpMethod.GET, ATENDIMENTOS + "/" + semPlano, null)).hasStatus(404);
        assertThat(chamar(restrito, HttpMethod.GET, ATENDIMENTOS + "/pessoas/" + ana, null)).bodyJson()
                .extractingPath("$.itens[*].id").asArray().containsExactly(noCd);
        assertThat(chamar(restrito, HttpMethod.GET, ATENDIMENTOS + "/painel", null)).bodyJson()
                .extractingPath("$.pendentes").isEqualTo(1);
        assertThat(chamar(restrito, HttpMethod.POST, ATENDIMENTOS, daAna(bd, "SOLICITACAO", curto, HOJE))).hasStatus(403);
        assertThat(chamar(restrito, HttpMethod.POST, ATENDIMENTOS, daAna(null, "SOLICITACAO", curto, HOJE)))
                .hasStatus(403);
        String bruno = criarParticipante(OUTRO_CPF, "Bruno Lima");
        assertThat(chamar(restrito, HttpMethod.GET, ATENDIMENTOS + "/pessoas/" + bruno, null)).hasStatus(404);
        assertThat(chamar("atendente", HttpMethod.PUT, ATENDIMENTOS + "/" + noCd + "/encaminhamento",
                "{\"responsavel\": \"outro\", \"motivo\": \"Férias\", \"versao\": 99}")).hasStatus(409);
    }

    @Test
    void administraAssuntos() {
        assertThat(chamar("atendente", HttpMethod.POST, ATENDIMENTOS + "/assuntos", assuntoJson("Teste", 5, true, 0)))
                .hasStatus(403);
        assertThat(chamar("gestor", HttpMethod.POST, ATENDIMENTOS + "/assuntos", assuntoJson("TESTE CURTO", 5, true, 0)))
                .as("repetido").hasStatus(409);
        String existente = registrarId(daAna(cd, "SOLICITACAO", curto, HOJE));
        assertThat(chamar("gestor", HttpMethod.PUT, ATENDIMENTOS + "/assuntos/" + curto,
                assuntoJson("Teste curto", 9, false, 0))).hasStatusOk().bodyJson().extractingPath("$.versao").isEqualTo(1);
        assertThat(registrar(daAna(cd, "SOLICITACAO", curto, HOJE))).as("assunto inativo").hasStatus(422);
        assertThat(chamar("atendente", HttpMethod.GET, ATENDIMENTOS + "/" + existente, null)).as("mantém o prazo")
                .bodyJson().extractingPath("$.prazo").isEqualTo(HOJE.plusDays(5).toString());
        assertThat(alterar(existente, "classificacao", "\"tipo\": \"RECLAMACAO\", \"assuntoId\": \"" + curto + "\""))
                .as("mantém o assunto inativo").hasStatusOk();
    }

    private String criarAssunto(String nome, int prazo) {
        return criar(ATENDIMENTOS + "/assuntos", assuntoJson(nome, prazo, true, 0));
    }

    private static String assuntoJson(String nome, int prazo, boolean ativo, long versao) {
        return "{\"nome\": \"%s\", \"prazoDias\": %d, \"ativo\": %s, \"versao\": %d}"
                .formatted(nome, prazo, ativo, versao);
    }

    /** Registro para a Ana; sem plano, o assunto é geral. */
    private String daAna(String plano, String tipo, String assunto, LocalDate recebidoEm) {
        String doPlano = plano == null ? ""
                : "\"planoId\": \"%s\", \"patrocinadorId\": \"%s\",".formatted(plano, patrocinador);
        return """
                {"pessoaId": "%s", %s "tipo": "%s", "canal": "TELEFONE", "assuntoId": "%s",
                 "descricao": "Pediu o extrato", "recebidoEm": "%s"}
                """.formatted(ana, doPlano, tipo, assunto, recebidoEm);
    }

    private MvcTestResult registrar(String corpo) {
        return chamar("atendente", HttpMethod.POST, ATENDIMENTOS, corpo);
    }

    private String registrarId(String corpo) {
        MvcTestResult resultado = registrar(corpo);
        assertThat(resultado).hasStatus(201);
        return ler(resultado, "$.id");
    }

    private void concluir(String id) {
        assertThat(alterar(id, "conclusao", "\"resultado\": \"ATENDIDO\", \"resposta\": \"Feito\"")).hasStatusOk();
    }

    private MvcTestResult pesquisar(String corpo) {
        return chamar("atendente", HttpMethod.POST, ATENDIMENTOS + "/pesquisa", corpo);
    }

    private MvcTestResult alterar(String id, String acao, String campos) {
        return alterar("atendente", id, acao, campos);
    }

    /** Envia uma alteração com a versão atual do atendimento. */
    private MvcTestResult alterar(String perfil, String id, String acao, String campos) {
        long versao = jdbc.queryForObject("SELECT versao FROM atendimento WHERE id = CAST(? AS uuid)", Long.class, id);
        return chamar(perfil, HttpMethod.PUT, ATENDIMENTOS + "/" + id + "/" + acao,
                "{%s, \"versao\": %d}".formatted(campos, versao));
    }
}
