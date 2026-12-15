package api.exemplo.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;

/** The API's single error body, built by the advice. Every error goes out in this format. */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApiError(
    HttpStatus status,
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy HH:mm:ss") LocalDateTime timestamp,
    String message,
    String debugMessage,
    List<String> listaMensagens) {

    public ApiError(HttpStatus status, String message, Throwable causa) {
        this(status, LocalDateTime.now(), message, causa != null ? causa.getMessage() : "", List.of());
    }
}
