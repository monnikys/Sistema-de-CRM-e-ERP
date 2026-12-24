package br.com.sistemacrmerp.cobranca.interno;

import java.util.List;
import java.util.UUID;

import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.AtualizacaoEntrada;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.CobrancaEntrada;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.CobrancaResumo;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.CobrancaSaida;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.ContatoEntrada;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.DevedorSaida;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.GeracaoEntrada;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.GeracaoSaida;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.MotivoEntrada;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.NotificacaoEntrada;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.PainelSaida;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.PesquisaCobranca;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.ProgramadaEntrada;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.ProgramadaSaida;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.RecebimentoEntrada;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.RegraEntrada;
import br.com.sistemacrmerp.cobranca.interno.CobrancaDados.RegraSaida;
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
@RequestMapping("/api/cobrancas")
class CobrancaControlador {

    private final CobrancaServico cobrancas;
    private final ProgramadaServico programadas;
    private final RegraServico regras;
    private final PainelCobrancaServico painel;

    CobrancaControlador(CobrancaServico cobrancas, ProgramadaServico programadas, RegraServico regras,
            PainelCobrancaServico painel) {
        this.cobrancas = cobrancas;
        this.programadas = programadas;
        this.regras = regras;
        this.painel = painel;
    }

    @GetMapping("/regras")
    List<RegraSaida> listarRegras() {
        return regras.listar();
    }

    @PutMapping("/regras/{planoId}")
    RegraSaida gravarRegra(@PathVariable UUID planoId, @Valid @RequestBody RegraEntrada dados) {
        return regras.gravar(planoId, dados);
    }

    @PostMapping("/programadas")
    @ResponseStatus(HttpStatus.CREATED)
    ProgramadaSaida programar(@Valid @RequestBody ProgramadaEntrada dados) {
        return programadas.criar(dados);
    }

    @PutMapping("/programadas/{id}")
    ProgramadaSaida alterarProgramada(@PathVariable UUID id, @Valid @RequestBody ProgramadaEntrada dados) {
        return programadas.alterar(id, dados);
    }

    @PostMapping("/geracao")
    GeracaoSaida gerar(@Valid @RequestBody GeracaoEntrada dados) {
        return programadas.gerar(dados);
    }

    @GetMapping("/painel")
    PainelSaida painel() {
        return painel.painel();
    }

    @GetMapping("/inadimplencia")
    Pagina<DevedorSaida> inadimplencia(@RequestParam(defaultValue = "0") int pagina) {
        return painel.inadimplencia(Math.max(0, pagina));
    }

    @PostMapping("/pesquisa")
    Pagina<CobrancaResumo> pesquisar(@Valid @RequestBody PesquisaCobranca pesquisa) {
        return cobrancas.pesquisar(pesquisa);
    }

    @GetMapping("/pessoas/{pessoaId}")
    Pagina<CobrancaResumo> daPessoa(@PathVariable UUID pessoaId, @RequestParam(defaultValue = "0") int pagina) {
        return cobrancas.daPessoa(pessoaId, Math.max(0, pagina));
    }

    @GetMapping("/pessoas/{pessoaId}/programadas")
    List<ProgramadaSaida> programadasDaPessoa(@PathVariable UUID pessoaId) {
        return programadas.daPessoa(pessoaId);
    }

    @GetMapping("/{id}")
    CobrancaSaida buscar(@PathVariable UUID id) {
        return cobrancas.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CobrancaSaida criar(@Valid @RequestBody CobrancaEntrada dados) {
        return cobrancas.criar(dados);
    }

    @PostMapping("/{id}/contatos")
    @ResponseStatus(HttpStatus.CREATED)
    CobrancaSaida registrarContato(@PathVariable UUID id, @Valid @RequestBody ContatoEntrada dados) {
        return cobrancas.registrarContato(id, dados);
    }

    @PutMapping("/{id}/notificacao")
    CobrancaSaida notificar(@PathVariable UUID id, @Valid @RequestBody NotificacaoEntrada dados) {
        return cobrancas.notificar(id, dados);
    }

    @PutMapping("/{id}/atualizacao")
    CobrancaSaida atualizar(@PathVariable UUID id, @Valid @RequestBody AtualizacaoEntrada dados) {
        return cobrancas.atualizar(id, dados);
    }

    @PostMapping("/{id}/recebimentos")
    @ResponseStatus(HttpStatus.CREATED)
    CobrancaSaida receber(@PathVariable UUID id, @Valid @RequestBody RecebimentoEntrada dados) {
        return cobrancas.receber(id, dados);
    }

    @PutMapping("/{id}/recebimentos/{recebimentoId}/estorno")
    CobrancaSaida estornar(@PathVariable UUID id, @PathVariable UUID recebimentoId,
            @Valid @RequestBody MotivoEntrada dados) {
        return cobrancas.estornar(id, recebimentoId, dados);
    }

    @PutMapping("/{id}/cancelamento")
    CobrancaSaida cancelar(@PathVariable UUID id, @Valid @RequestBody MotivoEntrada dados) {
        return cobrancas.cancelar(id, dados);
    }
}
