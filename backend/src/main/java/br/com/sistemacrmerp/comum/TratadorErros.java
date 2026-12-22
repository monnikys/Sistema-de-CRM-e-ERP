package br.com.sistemacrmerp.comum;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Converte as exceções em respostas padronizadas (RFC 9457), com mensagens em português e
 * sem repetir os valores recebidos, que podem conter dados pessoais.
 */
@RestControllerAdvice
class TratadorErros extends ResponseEntityExceptionHandler {

    @ExceptionHandler
    ProblemDetail regraViolada(RegraNegocioExcecao excecao) {
        return problema(HttpStatus.UNPROCESSABLE_CONTENT, "Regra de negócio não atendida", excecao.getMessage());
    }

    @ExceptionHandler
    ProblemDetail conflito(ConflitoExcecao excecao) {
        return problema(HttpStatus.CONFLICT, "Conflito", excecao.getMessage());
    }

    @ExceptionHandler
    ProblemDetail naoEncontrado(NaoEncontradoExcecao excecao) {
        return problema(HttpStatus.NOT_FOUND, "Não encontrado", excecao.getMessage());
    }

    /** Cobre gravações simultâneas, que passam pelas verificações da aplicação e param no banco. */
    @ExceptionHandler({DataIntegrityViolationException.class, OptimisticLockingFailureException.class})
    ProblemDetail conflitoNoBanco() {
        return problema(HttpStatus.CONFLICT, "Conflito",
                "O registro já existe ou foi alterado por outra pessoa. Recarregue a página e tente novamente.");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException excecao,
            HttpHeaders cabecalhos, HttpStatusCode situacao, WebRequest requisicao) {
        Map<String, String> campos = new LinkedHashMap<>();
        for (FieldError erro : excecao.getBindingResult().getFieldErrors()) {
            campos.putIfAbsent(erro.getField(), erro.getDefaultMessage());
        }
        ProblemDetail corpo = problema(HttpStatus.BAD_REQUEST, "Dados inválidos", "Verifique os campos informados.");
        corpo.setProperty("campos", campos);
        return ResponseEntity.badRequest().body(corpo);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException excecao,
            HttpHeaders cabecalhos, HttpStatusCode situacao, WebRequest requisicao) {
        return ResponseEntity.badRequest().body(problema(HttpStatus.BAD_REQUEST, "Dados inválidos",
                "O conteúdo enviado não está no formato esperado."));
    }

    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException excecao,
            HttpHeaders cabecalhos, HttpStatusCode situacao, WebRequest requisicao) {
        return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE).body(problema(HttpStatus.CONTENT_TOO_LARGE,
                "Arquivo muito grande", "O arquivo passa do tamanho máximo. Divida-o em partes menores."));
    }

    private static ProblemDetail problema(HttpStatus situacao, String titulo, String detalhe) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(situacao, detalhe);
        problema.setTitle(titulo);
        return problema;
    }
}
