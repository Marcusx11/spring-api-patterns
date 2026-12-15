package api.exemplo.vo;

/**
 * Filters for the examples listing, received as a query string ({@code ?nome=...&ativo=true}).
 * A {@code null} {@code nome} or {@code ativo} doesn't filter.
 */
public record ExemploFiltroVO(
    String nome,
    Boolean ativo) {
}
