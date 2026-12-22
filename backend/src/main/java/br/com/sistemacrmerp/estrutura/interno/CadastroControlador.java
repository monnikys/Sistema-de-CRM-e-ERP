package br.com.sistemacrmerp.estrutura.interno;

import java.util.List;
import java.util.UUID;

import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.EntidadeEntrada;
import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.EntidadeSaida;
import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.PatrocinadorEntrada;
import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.PatrocinadorSaida;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class CadastroControlador {

    private final CadastroServico servico;

    CadastroControlador(CadastroServico servico) {
        this.servico = servico;
    }

    @GetMapping("/api/entidade")
    EntidadeSaida buscarEntidade() {
        return servico.buscarEntidade();
    }

    @PutMapping("/api/entidade")
    EntidadeSaida salvarEntidade(@Valid @RequestBody EntidadeEntrada dados) {
        return servico.salvarEntidade(dados);
    }

    @GetMapping("/api/patrocinadores")
    List<PatrocinadorSaida> listarPatrocinadores() {
        return servico.listarPatrocinadores();
    }

    @PostMapping("/api/patrocinadores")
    @ResponseStatus(HttpStatus.CREATED)
    PatrocinadorSaida criarPatrocinador(@Valid @RequestBody PatrocinadorEntrada dados) {
        return servico.criarPatrocinador(dados);
    }

    @PutMapping("/api/patrocinadores/{id}")
    PatrocinadorSaida alterarPatrocinador(@PathVariable UUID id, @Valid @RequestBody PatrocinadorEntrada dados) {
        return servico.alterarPatrocinador(id, dados);
    }
}
