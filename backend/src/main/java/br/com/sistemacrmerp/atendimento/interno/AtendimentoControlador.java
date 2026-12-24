package br.com.sistemacrmerp.atendimento.interno;

import java.util.List;
import java.util.UUID;

import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.AndamentoEntrada;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.AssuntoEntrada;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.AssuntoSaida;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.AtendimentoEntrada;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.AtendimentoResumo;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.AtendimentoSaida;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.ClassificacaoEntrada;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.ConclusaoEntrada;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.EncaminhamentoEntrada;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.EsperaEntrada;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.PainelSaida;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.PesquisaEntrada;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.PrazoEntrada;
import br.com.sistemacrmerp.atendimento.interno.AtendimentoDados.ReaberturaEntrada;
import br.com.sistemacrmerp.comum.Pagina;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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
@RequestMapping("/api/atendimentos")
class AtendimentoControlador {

    private final AtendimentoServico atendimentos;
    private final AssuntoServico assuntos;
    private final PainelServico painel;

    AtendimentoControlador(AtendimentoServico atendimentos, AssuntoServico assuntos, PainelServico painel) {
        this.atendimentos = atendimentos;
        this.assuntos = assuntos;
        this.painel = painel;
    }

    @GetMapping("/assuntos")
    List<AssuntoSaida> listarAssuntos() {
        return assuntos.listar();
    }

    @PostMapping("/assuntos")
    @ResponseStatus(HttpStatus.CREATED)
    AssuntoSaida criarAssunto(@Valid @RequestBody AssuntoEntrada dados) {
        return assuntos.criar(dados);
    }

    @PutMapping("/assuntos/{id}")
    AssuntoSaida alterarAssunto(@PathVariable UUID id, @Valid @RequestBody AssuntoEntrada dados) {
        return assuntos.alterar(id, dados);
    }

    @GetMapping("/painel")
    PainelSaida painel() {
        return painel.painel();
    }

    @PostMapping("/pesquisa")
    Pagina<AtendimentoResumo> pesquisar(@Valid @RequestBody PesquisaEntrada pesquisa) {
        return atendimentos.pesquisar(pesquisa);
    }

    @GetMapping("/pessoas/{pessoaId}")
    Pagina<AtendimentoResumo> daPessoa(@PathVariable UUID pessoaId, @RequestParam(defaultValue = "0") int pagina) {
        return atendimentos.daPessoa(pessoaId, Math.max(0, pagina));
    }

    @GetMapping("/{id}")
    AtendimentoSaida buscar(@PathVariable UUID id) {
        return atendimentos.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    AtendimentoSaida registrar(@Valid @RequestBody AtendimentoEntrada dados) {
        return atendimentos.registrar(dados);
    }

    @PostMapping("/{id}/andamentos")
    @ResponseStatus(HttpStatus.CREATED)
    AtendimentoSaida incluirAndamento(@PathVariable UUID id, @Valid @RequestBody AndamentoEntrada dados) {
        return atendimentos.incluirAndamento(id, dados);
    }

    @PutMapping("/{id}/encaminhamento")
    AtendimentoSaida encaminhar(@PathVariable UUID id, @Valid @RequestBody EncaminhamentoEntrada dados) {
        return atendimentos.encaminhar(id, dados);
    }

    @PutMapping("/{id}/espera")
    AtendimentoSaida mudarEspera(@PathVariable UUID id, @Valid @RequestBody EsperaEntrada dados) {
        return atendimentos.mudarEspera(id, dados);
    }

    @PutMapping("/{id}/classificacao")
    AtendimentoSaida classificar(@PathVariable UUID id, @Valid @RequestBody ClassificacaoEntrada dados) {
        return atendimentos.classificar(id, dados);
    }

    @PutMapping("/{id}/prazo")
    AtendimentoSaida alterarPrazo(@PathVariable UUID id, @Valid @RequestBody PrazoEntrada dados) {
        return atendimentos.alterarPrazo(id, dados);
    }

    @PutMapping("/{id}/conclusao")
    AtendimentoSaida concluir(@PathVariable UUID id, @Valid @RequestBody ConclusaoEntrada dados) {
        return atendimentos.concluir(id, dados);
    }

    @PutMapping("/{id}/reabertura")
    AtendimentoSaida reabrir(@PathVariable UUID id, @Valid @RequestBody ReaberturaEntrada dados) {
        return atendimentos.reabrir(id, dados);
    }
}
