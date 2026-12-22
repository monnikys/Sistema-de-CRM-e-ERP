package br.com.sistemacrmerp.estrutura.interno;

import java.util.List;
import java.util.UUID;

import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.ConvenioEntrada;
import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.PlanoEntrada;
import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.PlanoResumo;
import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.PlanoSaida;
import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.RegulamentoEntrada;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/planos")
class PlanoControlador {

    private final PlanoServico servico;

    PlanoControlador(PlanoServico servico) {
        this.servico = servico;
    }

    @GetMapping
    List<PlanoResumo> listar() {
        return servico.listar();
    }

    @GetMapping("/{id}")
    PlanoSaida buscar(@PathVariable UUID id) {
        return servico.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    PlanoSaida criar(@Valid @RequestBody PlanoEntrada dados) {
        return servico.criar(dados);
    }

    @PutMapping("/{id}")
    PlanoSaida alterar(@PathVariable UUID id, @Valid @RequestBody PlanoEntrada dados) {
        return servico.alterar(id, dados);
    }

    @PostMapping("/{id}/regulamentos")
    @ResponseStatus(HttpStatus.CREATED)
    PlanoSaida incluirRegulamento(@PathVariable UUID id, @Valid @RequestBody RegulamentoEntrada dados) {
        return servico.incluirRegulamento(id, dados);
    }

    @PutMapping("/{id}/regulamentos/{regulamentoId}")
    PlanoSaida alterarRegulamento(@PathVariable UUID id, @PathVariable UUID regulamentoId,
            @Valid @RequestBody RegulamentoEntrada dados) {
        return servico.alterarRegulamento(id, regulamentoId, dados);
    }

    @PostMapping("/{id}/convenios")
    @ResponseStatus(HttpStatus.CREATED)
    PlanoSaida incluirConvenio(@PathVariable UUID id, @Valid @RequestBody ConvenioEntrada dados) {
        return servico.incluirConvenio(id, dados);
    }

    @PutMapping("/{id}/convenios/{convenioId}")
    PlanoSaida alterarConvenio(@PathVariable UUID id, @PathVariable UUID convenioId,
            @Valid @RequestBody ConvenioEntrada dados) {
        return servico.alterarConvenio(id, convenioId, dados);
    }
}
