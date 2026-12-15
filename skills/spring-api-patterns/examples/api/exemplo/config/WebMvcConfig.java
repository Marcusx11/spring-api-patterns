package api.exemplo.config;

import api.exemplo.controller.ExemploController;
import api.exemplo.interceptor.AutenticacaoTokenInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Registers the interceptors and the routes that don't require authentication.
 *
 * <p>Infrastructure routes come from the {@code seguranca.rotas-publicas} property. Anonymous business
 * routes are declared here, from the controller's constant, so none can appear without going through
 * code review.</p>
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private static final String ROTA_RESUMO_PUBLICO = ExemploController.ROTA_RESUMO_PUBLICO;

    @Value("${seguranca.rotas-publicas}")
    private String rotasPublicasConfiguradas;

    private final AutenticacaoTokenInterceptor autenticacaoTokenInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(autenticacaoTokenInterceptor)
            .addPathPatterns("/**")
            .excludePathPatterns(ROTA_RESUMO_PUBLICO)
            .excludePathPatterns(rotasPublicasConfiguradas.split(","));
    }
}
