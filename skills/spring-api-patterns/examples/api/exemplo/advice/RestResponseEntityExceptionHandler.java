package api.exemplo.advice;

import api.exemplo.config.MensagensConfig.MensagemResolver;
import api.exemplo.vo.ApiError;
import feign.RetryableException;
import lib.exemplo.client.exception.IntegracaoServicoException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Single place where exceptions are turned into HTTP responses.
 *
 * <p>Controllers and services don't build error responses: they throw the exception, and this class
 * picks the status and resolves the text from the message code in {@code mensagens.properties}.</p>
 */
@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RestResponseEntityExceptionHandler extends ResponseEntityExceptionHandler {

    private final MensagemResolver mensagemResolver;

    @ExceptionHandler(IntegracaoServicoException.class)
    protected ResponseEntity<ApiError> handleIntegracaoServico(IntegracaoServicoException e) {
        log.error("Erro de integração com {} em {}: status {} - {}",
            e.getNomeServico(), e.getMetodo(), e.getStatusOrigem(), e.getMessage());
        HttpStatus status = HttpStatus.BAD_GATEWAY;
        if (e.getStatusOrigem() < 500) {
            status = HttpStatus.valueOf(e.getStatusOrigem());
        }
        String codigo = StringUtils.defaultIfBlank(e.getMessage(), "erro.integracao.servico");
        return buildResponseEntity(new ApiError(status, mensagemResolver.resolver(codigo), e));
    }

    @ExceptionHandler(ResponseStatusException.class)
    protected ResponseEntity<ApiError> handleResponseStatus(ResponseStatusException e) {
        HttpStatus status = HttpStatus.valueOf(e.getStatusCode().value());
        String mensagem = mensagemResolver.resolver(e.getReason());
        log.warn("Requisição rejeitada: {} - {}", status, mensagem);
        return buildResponseEntity(new ApiError(status, mensagem, e));
    }

    @ExceptionHandler(RetryableException.class)
    protected ResponseEntity<ApiError> handleServicoIndisponivel(RetryableException e) {
        log.error("Serviço indisponível: {}", e.getMessage());
        String mensagem = mensagemResolver.resolver("servico.temporariamente.indisponivel");
        return buildResponseEntity(new ApiError(HttpStatus.SERVICE_UNAVAILABLE, mensagem, e));
    }

    @ExceptionHandler(Exception.class)
    protected ResponseEntity<ApiError> handleDefaultException(Exception e) {
        log.error("Erro inesperado", e);
        String mensagem = mensagemResolver.resolver("erro.inesperado");
        return buildResponseEntity(new ApiError(HttpStatus.INTERNAL_SERVER_ERROR, mensagem, e));
    }

    private ResponseEntity<ApiError> buildResponseEntity(ApiError apiError) {
        HttpStatus status = apiError.status() != null ? apiError.status() : HttpStatus.INTERNAL_SERVER_ERROR;
        return ResponseEntity.status(status)
            .contentType(MediaType.APPLICATION_JSON)
            .body(apiError);
    }
}
