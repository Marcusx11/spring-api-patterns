package api.exemplo.service;

import api.exemplo.repository.ExemploRepository;
import api.exemplo.vo.ExemploFiltroVO;
import api.exemplo.vo.ExemploVO;
import java.time.LocalDateTime;
import lib.exemplo.entidade.Exemplo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Business rules for the examples CRUD.
 *
 * <p>Every public method is an entry point called by the controller or the cron, so it owns the
 * transaction. {@link ItemExemploService} runs inside that transaction, never saves anything itself,
 * and the items reach the database through the cascade when {@code Exemplo} is saved, once.</p>
 *
 * <p>Methods return entities, to the controller or to another service; the controller converts
 * them to VOs when it builds the response.</p>
 *
 * <p>Errors are thrown with a message code (see {@code mensagens.properties}), never with text: the
 * advice resolves the code and builds the response.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExemploService {

    private static final int DIAS_SEM_ATUALIZACAO_PARA_INATIVAR = 90;

    private final ExemploRepository exemploRepository;
    private final ItemExemploService itemExemploService;

    @Transactional(readOnly = true)
    public Page<Exemplo> buscar(ExemploFiltroVO filtros, Pageable pageable) {
        return exemploRepository
            .buscarPorFiltros(StringUtils.trimToNull(filtros.nome()), filtros.ativo(), pageable);
    }

    @Transactional(readOnly = true)
    public Exemplo buscarPorId(Long id) {
        return buscarEntidade(id);
    }

    @Transactional(readOnly = true)
    public long contarAtivos() {
        return exemploRepository.countByAtivoTrue();
    }

    @Transactional(rollbackFor = Throwable.class)
    public Exemplo criar(ExemploVO exemploVO) {
        String nome = validarNome(exemploVO.nome(), null);
        Exemplo exemplo = new Exemplo();
        exemplo.setNome(nome);
        exemplo.setDescricao(StringUtils.trimToNull(exemploVO.descricao()));
        exemplo.setAtivo(true);
        exemplo.setDataCriacao(LocalDateTime.now());
        exemplo.setDataAtualizacao(exemplo.getDataCriacao());
        itemExemploService.substituirItens(exemplo, exemploVO.itens());
        return exemploRepository.save(exemplo);
    }

    @Transactional(rollbackFor = Throwable.class)
    public Exemplo atualizar(Long id, ExemploVO exemploVO) {
        Exemplo exemplo = buscarEntidade(id);
        exemplo.setNome(validarNome(exemploVO.nome(), id));
        exemplo.setDescricao(StringUtils.trimToNull(exemploVO.descricao()));
        exemplo.setAtivo(Boolean.TRUE.equals(exemploVO.ativo()));
        exemplo.setDataAtualizacao(LocalDateTime.now());
        itemExemploService.substituirItens(exemplo, exemploVO.itens());
        return exemploRepository.save(exemplo);
    }

    @Transactional(rollbackFor = Throwable.class)
    public void excluir(Long id) {
        exemploRepository.delete(buscarEntidade(id));
    }

    @Transactional(rollbackFor = Throwable.class)
    public int inativarSemAtualizacao() {
        LocalDateTime limite = LocalDateTime.now().minusDays(DIAS_SEM_ATUALIZACAO_PARA_INATIVAR);
        int inativados = exemploRepository.inativarSemAtualizacaoDesde(limite);
        log.info("{} exemplo(s) inativado(s) sem atualização desde {}", inativados, limite);
        return inativados;
    }

    private Exemplo buscarEntidade(Long id) {
        return exemploRepository.buscarComItensPorId(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "exemplo.nao.encontrado"));
    }

    private String validarNome(String nome, Long idAtual) {
        String nomeNormalizado = StringUtils.normalizeSpace(nome);
        if (StringUtils.isBlank(nomeNormalizado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "exemplo.nome.obrigatorio");
        }
        if (existeNomeDuplicado(nomeNormalizado, idAtual)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "exemplo.nome.duplicado|" + nomeNormalizado);
        }
        return nomeNormalizado;
    }

    private boolean existeNomeDuplicado(String nome, Long idAtual) {
        if (idAtual == null) {
            return exemploRepository.existsByNomeIgnoreCase(nome);
        }
        return exemploRepository.existsByNomeIgnoreCaseAndIdNot(nome, idAtual);
    }
}
