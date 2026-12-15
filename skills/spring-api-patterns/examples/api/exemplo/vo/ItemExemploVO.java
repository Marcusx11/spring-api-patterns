package api.exemplo.vo;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import lib.exemplo.entidade.ItemExemplo;

/** An item of an example, as received in requests and returned in responses inside {@link ExemploVO}. */
public record ItemExemploVO(
    Long id,
    String descricao,
    Integer quantidade) {

    public static ItemExemploVO de(ItemExemplo item) {
        if (item == null) {
            return null;
        }

        return new ItemExemploVO(
            item.getId(),
            item.getDescricao(),
            item.getQuantidade()
        );
    }

    public static List<ItemExemploVO> deLista(List<ItemExemplo> itens) {
        if (itens == null) {
            return Collections.emptyList();
        }

        return itens.stream()
            .map(ItemExemploVO::de)
            .filter(Objects::nonNull)
            .toList();
    }
}
