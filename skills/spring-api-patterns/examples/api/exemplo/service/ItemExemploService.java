package api.exemplo.service;

import api.exemplo.vo.ItemExemploVO;
import java.util.List;
import lib.exemplo.entidade.Exemplo;
import lib.exemplo.entidade.ItemExemplo;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Builds and validates the items of an {@link Exemplo}.
 *
 * <p>Only called from {@link ExemploService}, inside its transaction: it has no
 * {@code @Transactional} and never calls a repository to save. It only attaches the items to the
 * parent entity, and the cascade on {@code Exemplo.itens} persists them when the parent is saved.</p>
 */
@Service
public class ItemExemploService {

    public void substituirItens(Exemplo exemplo, List<ItemExemploVO> itensVO) {
        exemplo.getItens().clear();

        if (itensVO == null) {
            return;
        }

        for (ItemExemploVO itemVO : itensVO) {
            exemplo.getItens().add(montarItem(exemplo, itemVO));
        }
    }

    private ItemExemplo montarItem(Exemplo exemplo, ItemExemploVO itemVO) {
        String descricao = StringUtils.normalizeSpace(itemVO.descricao());

        if (StringUtils.isBlank(descricao)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "item.exemplo.descricao.obrigatoria");
        }

        if (itemVO.quantidade() == null || itemVO.quantidade() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "item.exemplo.quantidade.invalida|" + descricao);
        }

        ItemExemplo item = new ItemExemplo();
        item.setExemplo(exemplo);
        item.setDescricao(descricao);
        item.setQuantidade(itemVO.quantidade());
        return item;
    }
}
