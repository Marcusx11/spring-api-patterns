package api.exemplo.config;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;

/**
 * Business messages resolved by code from {@code mensagens.properties}.
 *
 * <p>Code throws exceptions with the message code, never with the text. That way the text changes in
 * one place, and the same code can be shown in another language.</p>
 */
@Configuration
public class MensagensConfig {

    public static final String BEAN_NAME = "mensagensApiExemplo";

    public static final String SEPARADOR_PARAMETROS = "|";

    private static final Locale LOCALE_PADRAO = Locale.forLanguageTag("pt-BR");

    @Bean(name = BEAN_NAME)
    public MessageSource mensagensMessageSource() {
        ReloadableResourceBundleMessageSource source = new ReloadableResourceBundleMessageSource();
        source.setBasename("classpath:mensagens");
        source.setDefaultEncoding(StandardCharsets.ISO_8859_1.name());
        source.setCacheSeconds(-1);
        source.setUseCodeAsDefaultMessage(true);
        return source;
    }

    @Bean
    public MensagemResolver mensagemResolver(@Qualifier(BEAN_NAME) MessageSource mensagensSource) {
        return new MensagemResolver(mensagensSource);
    }

    public static class MensagemResolver {

        private final MessageSource mensagensSource;

        public MensagemResolver(MessageSource mensagensSource) {
            this.mensagensSource = mensagensSource;
        }

        public String resolver(String codigoComParametros) {
            if (StringUtils.isBlank(codigoComParametros)) {
                return "";
            }
            String[] partes = StringUtils.splitPreserveAllTokens(codigoComParametros, SEPARADOR_PARAMETROS);
            String codigo = partes[0].trim();
            Object[] argumentos = partes.length > 1 ? Arrays.copyOfRange(partes, 1, partes.length) : null;
            return mensagensSource.getMessage(codigo, argumentos, codigo, LOCALE_PADRAO);
        }
    }
}
