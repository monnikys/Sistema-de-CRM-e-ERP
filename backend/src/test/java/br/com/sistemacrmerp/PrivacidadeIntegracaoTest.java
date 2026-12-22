package br.com.sistemacrmerp;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercita o inventário de tratamentos, os pedidos de titulares e o relatório do titular.
 */
class PrivacidadeIntegracaoTest extends TesteIntegracao {

    private static final String TRATAMENTO = """
            {"finalidade": "Administrar o plano", "dados": "Cadastro e inscrições", "origem": "Patrocinador",
             "baseLegal": "OBRIGACAO_LEGAL", "prazoGuarda": "Prazo definido pelo fundo", "versao": 0}
            """;

    @BeforeEach
    void prepararBanco() {
        limparBanco();
    }

    @Test
    void relatorioDoTitularTrazDadosCompletosEFicaRegistrado() {
        String patrocinador = criarPatrocinador();
        String plano = criarPlano("1990.0001-11", "BD", "ATIVO", "null");
        vincular(plano, patrocinador, null);
        String pessoa = criarParticipante();
        inscrever(pessoa, plano, patrocinador, "77", "ATIVO", "2000-01-01");
        assertThat(chamar("encarregado", HttpMethod.POST, "/api/privacidade/tratamentos", TRATAMENTO))
                .hasStatus(201);

        String caminho = "/api/privacidade/titulares/" + pessoa + "/relatorio";
        assertThat(chamar("encarregado", HttpMethod.GET, caminho, null)).hasStatusOk()
                .bodyJson().isLenientlyEqualTo("""
                        {"titular": {"cpf": "529.982.247-25", "nome": "Ana Souza", "inscricoes": [
                            {"plano": "Plano BD", "patrocinador": "Empresa Exemplo", "matricula": "77"}]},
                         "tratamentos": [{"finalidade": "Administrar o plano", "baseLegal": "OBRIGACAO_LEGAL"}]}
                        """);
        assertThat(chamar("auditor", HttpMethod.GET, "/api/auditoria?titularId=" + pessoa, null))
                .bodyJson().extractingPath("$.itens[0].recurso").isEqualTo("relatorio-titular");
        assertThat(chamar("gestor", HttpMethod.GET, caminho, null)).hasStatus(403);
    }

    @Test
    void acompanhaPedidoDoTitularAteAResposta() {
        String pessoa = criarParticipante();
        LocalDate data = LocalDate.now().minusDays(20);
        var pedido = chamar("encarregado", HttpMethod.POST, "/api/privacidade/pedidos", """
                {"pessoaId": "%s", "tipo": "CONFIRMACAO_OU_ACESSO", "descricao": "Quer seus dados",
                 "dataPedido": "%s"}
                """.formatted(pessoa, data));
        assertThat(pedido).hasStatus(201).bodyJson().isLenientlyEqualTo("""
                {"situacao": "ABERTO", "nome": "Ana Souza", "prazo": "%s", "atrasado": true}
                """.formatted(data.plusDays(15)));
        String caminho = "/api/privacidade/pedidos/" + ler(pedido, "$.id");

        assertThat(chamar("encarregado", HttpMethod.PUT, caminho, "{\"situacao\": \"ATENDIDO\", \"versao\": 0}"))
                .as("conclusão sem resposta").hasStatus(422);
        assertThat(chamar("encarregado", HttpMethod.PUT, caminho, """
                {"situacao": "ATENDIDO", "resposta": "Relatório entregue", "versao": 0}
                """)).hasStatusOk().bodyJson().extractingPath("$.atrasado").isEqualTo(false);
        assertThat(chamar("encarregado", HttpMethod.PUT, caminho, "{\"situacao\": \"ABERTO\", \"versao\": 1}"))
                .as("pedido concluído").hasStatus(422);
        assertThat(chamar("encarregado", HttpMethod.GET, "/api/privacidade/pedidos", null))
                .bodyJson().extractingPath("$.itens[0].situacao").isEqualTo("ATENDIDO");
    }
}
