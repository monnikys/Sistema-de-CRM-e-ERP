package br.com.sistemacrmerp.acesso.interno;

import java.util.List;
import java.util.UUID;

import br.com.sistemacrmerp.acesso.interno.AcessoServico.AutorizacaoEntrada;
import br.com.sistemacrmerp.acesso.interno.AcessoServico.AutorizacaoSaida;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/autorizacoes")
class AutorizacaoControlador {

    private final AcessoServico servico;

    AutorizacaoControlador(AcessoServico servico) {
        this.servico = servico;
    }

    @GetMapping
    List<AutorizacaoSaida> listar() {
        return servico.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    AutorizacaoSaida incluir(@Valid @RequestBody AutorizacaoEntrada dados) {
        return servico.incluir(dados);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluir(@PathVariable UUID id, @RequestParam(defaultValue = "false") boolean confirmada) {
        servico.excluir(id, confirmada);
    }
}
