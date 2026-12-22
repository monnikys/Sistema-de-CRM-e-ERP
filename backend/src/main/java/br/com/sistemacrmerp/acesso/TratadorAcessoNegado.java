package br.com.sistemacrmerp.acesso;

import java.io.IOException;
import java.util.Map;

import br.com.sistemacrmerp.auditoria.TrilhaAuditoria;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Responde às operações recusadas: as do perfil, barradas antes do controlador, são registradas
 * aqui; as da restrição por plano e patrocinador já chegam registradas.
 */
@Component
@RestControllerAdvice
class TratadorAcessoNegado implements AccessDeniedHandler {

    private static final Logger LOG = LoggerFactory.getLogger(TratadorAcessoNegado.class);

    private final TrilhaAuditoria trilha;
    private final AccessDeniedHandler resposta = new BearerTokenAccessDeniedHandler();

    TratadorAcessoNegado(TrilhaAuditoria trilha) {
        this.trilha = trilha;
    }

    @Override
    public void handle(HttpServletRequest requisicao, HttpServletResponse saida, AccessDeniedException excecao)
            throws IOException, ServletException {
        try {
            trilha.registrarNegativa("api", null,
                    Map.of("metodo", requisicao.getMethod(), "caminho", requisicao.getRequestURI()));
        } catch (RuntimeException falha) {
            // A recusa vale mesmo que o registro falhe.
            LOG.error("Falha ao registrar na auditoria um acesso negado", falha);
        }
        resposta.handle(requisicao, saida, excecao);
    }

    @ExceptionHandler
    ProblemDetail foraDoEscopo(AcessoNegadoExcecao excecao) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, excecao.getMessage());
        problema.setTitle("Acesso negado");
        return problema;
    }
}
