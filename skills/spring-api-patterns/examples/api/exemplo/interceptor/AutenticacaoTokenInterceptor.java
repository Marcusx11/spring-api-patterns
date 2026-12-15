package api.exemplo.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lib.exemplo.util.TokenUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Requires a valid JWT on every request before it reaches the controllers.
 *
 * <p>Validation (signature and expiry) is delegated to the shared utility, the same one the other
 * services use. On failure, the interceptor throws the exception and lets the advice build the
 * response: it doesn't write to the {@code response}.</p>
 */
@Slf4j
@Component
public class AutenticacaoTokenInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
        @NonNull Object handler) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }

        try {
            TokenUtil.validar(request.getHeader(HttpHeaders.AUTHORIZATION));
        } catch (Exception e) {
            log.warn("Requisição rejeitada por token inválido: {} {} - {}",
                request.getMethod(), request.getRequestURI(), e.getMessage());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "token.invalido", e);
        }

        return true;
    }
}
