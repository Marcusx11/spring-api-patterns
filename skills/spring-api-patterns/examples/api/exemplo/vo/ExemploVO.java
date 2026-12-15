package api.exemplo.vo;

import java.time.LocalDateTime;
import java.util.List;
import lib.exemplo.entidade.Exemplo;

/**
 * An example as the API receives it in requests and returns it in responses.
 *
 * <p>{@link #de(Exemplo)} is the entity → VO conversion: the controller calls it with what the service
 * returns, and the items are converted by {@link ItemExemploVO#deLista(List)}.</p>
 */
public record ExemploVO(
    Long id,
    String nome,
    String descricao,
    Boolean ativo,
    LocalDateTime dataAtualizacao,
    List<ItemExemploVO> itens) {

    public static ExemploVO de(Exemplo exemplo) {
        if (exemplo == null) {
            return null;
        }

        return new ExemploVO(
            exemplo.getId(),
            exemplo.getNome(),
            exemplo.getDescricao(),
            exemplo.getAtivo(),
            exemplo.getDataAtualizacao(),
            ItemExemploVO.deLista(exemplo.getItens())
        );
    }
}
