package api.exemplo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Main class of an API that is part of a microservice ecosystem.
 *
 * <p>The packages declared here tell where each part of the code comes from:</p>
 * <ul>
 *   <li>{@code api.exemplo}: this API's own code.</li>
 *   <li>{@code lib.exemplo.entidade}: shared library of JPA entities. Because it is in
 *       {@code @EntityScan}, this API has no {@code entity} package.</li>
 *   <li>{@code lib.exemplo.vo}: shared library of POJOs exchanged between services.</li>
 *   <li>{@code lib.exemplo.client}: HTTP clients for the other services.</li>
 *   <li>{@code lib.exemplo.util}: common utilities (token, formatting, parameters).</li>
 * </ul>
 */
@EnableAsync
@EntityScan({"lib.exemplo.entidade"})
@SpringBootApplication(
    scanBasePackages = {"api.exemplo", "lib.exemplo.entidade", "lib.exemplo.vo", "lib.exemplo.client", "lib.exemplo.util"})
public class ApiExemploApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiExemploApplication.class, args);
    }
}
