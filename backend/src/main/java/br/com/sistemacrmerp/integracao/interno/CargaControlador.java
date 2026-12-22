package br.com.sistemacrmerp.integracao.interno;

import java.io.IOException;
import java.util.UUID;

import br.com.sistemacrmerp.comum.Pagina;
import br.com.sistemacrmerp.integracao.interno.CargaRepositorio.Carga;
import br.com.sistemacrmerp.integracao.interno.CargaServico.Detalhe;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/cargas")
class CargaControlador {

    private final CargaServico servico;

    CargaControlador(CargaServico servico) {
        this.servico = servico;
    }

    @GetMapping
    Pagina<Carga> listar(@RequestParam(defaultValue = "0") int pagina) {
        return servico.listar(Math.max(0, pagina));
    }

    @GetMapping("/{id}")
    Detalhe buscar(@PathVariable UUID id) {
        return servico.buscar(id);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.ACCEPTED)
    Detalhe receber(@RequestParam MultipartFile arquivo) throws IOException {
        return servico.receber(arquivo.getOriginalFilename(), arquivo.getBytes());
    }

    @PostMapping("/{id}/reprocessamento")
    @ResponseStatus(HttpStatus.ACCEPTED)
    Detalhe reprocessar(@PathVariable UUID id) {
        return servico.reprocessar(id);
    }
}
