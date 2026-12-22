package br.com.sistemacrmerp.auditoria.interno;

import br.com.sistemacrmerp.auditoria.interno.AuditoriaServico.Filtro;
import br.com.sistemacrmerp.comum.Pagina;
import br.com.sistemacrmerp.comum.RegraNegocioExcecao;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Consulta à trilha de auditoria. Não existe rota para alterar nem apagar registros.
 */
@RestController
@RequestMapping("/api/auditoria")
class AuditoriaControlador {

    private final AuditoriaServico servico;

    AuditoriaControlador(AuditoriaServico servico) {
        this.servico = servico;
    }

    @GetMapping
    Pagina<RegistroAuditoria> pesquisar(Filtro filtro) {
        if (filtro.pagina() != null && filtro.pagina() < 0) {
            throw new RegraNegocioExcecao("A página informada não existe.");
        }
        return servico.pesquisar(filtro);
    }
}
