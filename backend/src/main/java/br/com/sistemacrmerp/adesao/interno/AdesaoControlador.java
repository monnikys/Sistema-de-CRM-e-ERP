package br.com.sistemacrmerp.adesao.interno;

import java.util.UUID;

import br.com.sistemacrmerp.adesao.interno.AdesaoDados.AgendaItem;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.AtividadeEntrada;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.CancelamentoEntrada;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.ConclusaoEntrada;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.DecisaoEntrada;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.EnvioEntrada;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.EtapaEntrada;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.FunilSaida;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.OportunidadeEntrada;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.OportunidadeResumo;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.OportunidadeSaida;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.PesquisaEntrada;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.PropostaEntrada;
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
@RequestMapping("/api/adesao")
class AdesaoControlador {

    private static final String PROPOSTA = "/oportunidades/{id}/propostas/{propostaId}";

    private final OportunidadeServico oportunidades;
    private final PropostaServico propostas;

    AdesaoControlador(OportunidadeServico oportunidades, PropostaServico propostas) {
        this.oportunidades = oportunidades;
        this.propostas = propostas;
    }

    @GetMapping("/funil")
    FunilSaida funil(@RequestParam(required = false) UUID planoId,
            @RequestParam(defaultValue = "false") boolean somenteMinhas) {
        return oportunidades.funil(planoId, somenteMinhas);
    }

    @GetMapping("/agenda")
    Pagina<AgendaItem> agenda(@RequestParam(defaultValue = "true") boolean somenteMinhas,
            @RequestParam(defaultValue = "0") int pagina) {
        return oportunidades.agenda(somenteMinhas, Math.max(0, pagina));
    }

    @PostMapping("/oportunidades/pesquisa")
    Pagina<OportunidadeResumo> pesquisar(@Valid @RequestBody PesquisaEntrada pesquisa) {
        return oportunidades.pesquisar(pesquisa);
    }

    @GetMapping("/oportunidades/{id}")
    OportunidadeSaida buscar(@PathVariable UUID id) {
        return oportunidades.buscar(id);
    }

    @PostMapping("/oportunidades")
    @ResponseStatus(HttpStatus.CREATED)
    OportunidadeSaida criar(@Valid @RequestBody OportunidadeEntrada dados) {
        return oportunidades.criar(dados);
    }

    @PutMapping("/oportunidades/{id}")
    OportunidadeSaida alterar(@PathVariable UUID id, @Valid @RequestBody OportunidadeEntrada dados) {
        return oportunidades.alterar(id, dados);
    }

    @PutMapping("/oportunidades/{id}/etapa")
    OportunidadeSaida mudarEtapa(@PathVariable UUID id, @Valid @RequestBody EtapaEntrada dados) {
        return oportunidades.mudarEtapa(id, dados);
    }

    @PostMapping("/oportunidades/{id}/atividades")
    @ResponseStatus(HttpStatus.CREATED)
    OportunidadeSaida incluirAtividade(@PathVariable UUID id, @Valid @RequestBody AtividadeEntrada dados) {
        return oportunidades.incluirAtividade(id, dados);
    }

    @PutMapping("/oportunidades/{id}/atividades/{atividadeId}/conclusao")
    OportunidadeSaida concluirAtividade(@PathVariable UUID id, @PathVariable UUID atividadeId,
            @Valid @RequestBody ConclusaoEntrada dados) {
        return oportunidades.concluirAtividade(id, atividadeId, dados);
    }

    @PostMapping("/oportunidades/{id}/propostas")
    @ResponseStatus(HttpStatus.CREATED)
    OportunidadeSaida criarProposta(@PathVariable UUID id, @Valid @RequestBody PropostaEntrada dados) {
        return propostas.criar(id, dados);
    }

    @PutMapping(PROPOSTA)
    OportunidadeSaida alterarProposta(@PathVariable UUID id, @PathVariable UUID propostaId,
            @Valid @RequestBody PropostaEntrada dados) {
        return propostas.alterar(id, propostaId, dados);
    }

    @PutMapping(PROPOSTA + "/envio")
    OportunidadeSaida enviarProposta(@PathVariable UUID id, @PathVariable UUID propostaId,
            @Valid @RequestBody EnvioEntrada dados) {
        return propostas.enviar(id, propostaId, dados);
    }

    @PutMapping(PROPOSTA + "/decisao")
    OportunidadeSaida decidirProposta(@PathVariable UUID id, @PathVariable UUID propostaId,
            @Valid @RequestBody DecisaoEntrada dados) {
        return propostas.decidir(id, propostaId, dados);
    }

    @PutMapping(PROPOSTA + "/cancelamento")
    OportunidadeSaida cancelarProposta(@PathVariable UUID id, @PathVariable UUID propostaId,
            @Valid @RequestBody CancelamentoEntrada dados) {
        return propostas.cancelar(id, propostaId, dados);
    }
}
