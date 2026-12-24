package br.com.sistemacrmerp.privacidade.interno;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import br.com.sistemacrmerp.adesao.ConsultaAdesao.AdesaoTitular;
import br.com.sistemacrmerp.atendimento.ConsultaAtendimento.AtendimentoTitular;
import br.com.sistemacrmerp.cobranca.ConsultaCobranca.CobrancasTitular;
import br.com.sistemacrmerp.pessoas.ConsultaPessoas.DadosTitular;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

/**
 * Formatos de entrada e saída da API de privacidade.
 */
final class PrivacidadeDados {

    private PrivacidadeDados() {
    }

    record TratamentoEntrada(
            @NotBlank @Size(max = 200) String finalidade,
            @NotBlank @Size(max = 1000) String dados,
            @NotBlank @Size(max = 500) String origem,
            @NotNull BaseLegal baseLegal,
            @Size(max = 1000) String compartilhamento,
            @NotBlank @Size(max = 500) String prazoGuarda,
            Long versao) {
    }

    record TratamentoSaida(UUID id, String finalidade, String dados, String origem, BaseLegal baseLegal,
            String compartilhamento, String prazoGuarda, long versao) {
    }

    record PedidoEntrada(
            @NotNull UUID pessoaId,
            @NotNull TipoPedido tipo,
            @NotBlank @Size(max = 2000) String descricao,
            @NotNull @PastOrPresent LocalDate dataPedido) {
    }

    record PedidoAndamento(@NotNull SituacaoPedido situacao, @Size(max = 4000) String resposta, Long versao) {
    }

    record PedidoSaida(UUID id, long numero, UUID pessoaId, String nome, TipoPedido tipo, SituacaoPedido situacao,
            String descricao, LocalDate dataPedido, LocalDate prazo, boolean atrasado, LocalDate dataConclusao,
            String resposta, long versao) {
    }

    /** Relatório entregue ao titular, com os dados completos e as informações do inventário. */
    record RelatorioTitular(Instant emitidoEm, DadosTitular titular, List<AdesaoTitular> adesoes,
            List<AtendimentoTitular> atendimentos, CobrancasTitular cobrancas, List<TratamentoSaida> tratamentos) {
    }
}
