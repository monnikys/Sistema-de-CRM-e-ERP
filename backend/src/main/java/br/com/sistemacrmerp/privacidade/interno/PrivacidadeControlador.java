package br.com.sistemacrmerp.privacidade.interno;

import java.util.List;
import java.util.UUID;

import br.com.sistemacrmerp.comum.Pagina;
import br.com.sistemacrmerp.privacidade.interno.PrivacidadeDados.PedidoAndamento;
import br.com.sistemacrmerp.privacidade.interno.PrivacidadeDados.PedidoEntrada;
import br.com.sistemacrmerp.privacidade.interno.PrivacidadeDados.PedidoSaida;
import br.com.sistemacrmerp.privacidade.interno.PrivacidadeDados.RelatorioTitular;
import br.com.sistemacrmerp.privacidade.interno.PrivacidadeDados.TratamentoEntrada;
import br.com.sistemacrmerp.privacidade.interno.PrivacidadeDados.TratamentoSaida;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/privacidade")
class PrivacidadeControlador {

    private final PrivacidadeServico servico;

    PrivacidadeControlador(PrivacidadeServico servico) {
        this.servico = servico;
    }

    @GetMapping("/tratamentos")
    List<TratamentoSaida> listarTratamentos() {
        return servico.listarTratamentos();
    }

    @PostMapping("/tratamentos")
    @ResponseStatus(HttpStatus.CREATED)
    TratamentoSaida criarTratamento(@Valid @RequestBody TratamentoEntrada dados) {
        return servico.criarTratamento(dados);
    }

    @PutMapping("/tratamentos/{id}")
    TratamentoSaida alterarTratamento(@PathVariable UUID id, @Valid @RequestBody TratamentoEntrada dados) {
        return servico.alterarTratamento(id, dados);
    }

    @GetMapping("/pedidos")
    Pagina<PedidoSaida> listarPedidos(@RequestParam(defaultValue = "0") int pagina) {
        return servico.listarPedidos(Math.max(0, pagina));
    }

    @PostMapping("/pedidos")
    @ResponseStatus(HttpStatus.CREATED)
    PedidoSaida abrirPedido(@Valid @RequestBody PedidoEntrada dados) {
        return servico.abrirPedido(dados);
    }

    @PutMapping("/pedidos/{id}")
    PedidoSaida andamento(@PathVariable UUID id, @Valid @RequestBody PedidoAndamento dados) {
        return servico.andamento(id, dados);
    }

    @GetMapping("/titulares/{pessoaId}/relatorio")
    ResponseEntity<RelatorioTitular> relatorio(@PathVariable UUID pessoaId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(servico.relatorio(pessoaId));
    }
}
