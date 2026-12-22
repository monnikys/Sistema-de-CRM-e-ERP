package br.com.sistemacrmerp.pessoas.interno;

import java.util.UUID;

import br.com.sistemacrmerp.comum.Pagina;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.DadosBancariosEntrada;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.InscricaoEntrada;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.ParticipanteAlteracao;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.ParticipanteEntrada;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.ParticipanteResumo;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.ParticipanteSaida;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.PesquisaEntrada;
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
@RequestMapping("/api/participantes")
class ParticipanteControlador {

    private final ParticipanteServico servico;

    ParticipanteControlador(ParticipanteServico servico) {
        this.servico = servico;
    }

    @PostMapping("/pesquisa")
    Pagina<ParticipanteResumo> pesquisar(@Valid @RequestBody PesquisaEntrada pesquisa) {
        return servico.pesquisar(pesquisa);
    }

    @GetMapping("/{id}")
    ParticipanteSaida buscar(@PathVariable UUID id) {
        return servico.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ParticipanteSaida criar(@Valid @RequestBody ParticipanteEntrada dados) {
        return servico.criar(dados);
    }

    @PutMapping("/{id}")
    ParticipanteSaida alterar(@PathVariable UUID id, @Valid @RequestBody ParticipanteAlteracao dados) {
        return servico.alterar(id, dados);
    }

    @PutMapping("/{id}/dados-bancarios")
    ParticipanteSaida alterarDadosBancarios(@PathVariable UUID id, @Valid @RequestBody DadosBancariosEntrada dados) {
        return servico.alterarDadosBancarios(id, dados);
    }

    @PostMapping("/{id}/inscricoes")
    @ResponseStatus(HttpStatus.CREATED)
    ParticipanteSaida incluirInscricao(@PathVariable UUID id, @Valid @RequestBody InscricaoEntrada dados) {
        return servico.incluirInscricao(id, dados);
    }

    @PutMapping("/{id}/inscricoes/{inscricaoId}")
    ParticipanteSaida alterarInscricao(@PathVariable UUID id, @PathVariable UUID inscricaoId,
            @Valid @RequestBody InscricaoEntrada dados) {
        return servico.alterarInscricao(id, inscricaoId, dados);
    }
}
