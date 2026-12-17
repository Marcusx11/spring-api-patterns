package api.exemplo.controller;

import api.exemplo.service.ExemploService;
import api.exemplo.vo.ExemploFiltroVO;
import api.exemplo.vo.ExemploVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * CRUD for examples. Each method logs the call, delegates to the service and returns the
 * {@link ResponseEntity}.
 *
 * <p>The service returns entities; this controller converts them with {@link ExemploVO#de}
 * when building the response, so an entity never goes out in the API's contract. Validation and errors belong to the service and
 * the advice.</p>
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping(ExemploController.ROTA_BASE)
public class ExemploController {

    public static final String ROTA_BASE = "/exemplos";

    private static final String CAMINHO_RESUMO_PUBLICO = "/resumo-publico";

    public static final String ROTA_RESUMO_PUBLICO = ROTA_BASE + CAMINHO_RESUMO_PUBLICO;

    private final ExemploService exemploService;

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Page<ExemploVO>> buscar(@ModelAttribute ExemploFiltroVO filtros, Pageable pageable) {
        log.info("ExemploController.buscar({})", filtros);
        return ResponseEntity.ok(exemploService.buscar(filtros, pageable).map(ExemploVO::de));
    }

    @GetMapping(path = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ExemploVO> buscarPorId(@PathVariable("id") Long id) {
        log.info("ExemploController.buscarPorId({})", id);
        return ResponseEntity.ok(ExemploVO.de(exemploService.buscarPorId(id)));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ExemploVO> criar(@RequestBody ExemploVO exemploVO) {
        log.info("ExemploController.criar({})", exemploVO.nome());
        return ResponseEntity.status(HttpStatus.CREATED).body(ExemploVO.de(exemploService.criar(exemploVO)));
    }

    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ExemploVO> atualizar(@PathVariable("id") Long id, @RequestBody ExemploVO exemploVO) {
        log.info("ExemploController.atualizar({})", id);
        return ResponseEntity.ok(ExemploVO.de(exemploService.atualizar(id, exemploVO)));
    }

    @DeleteMapping(path = "/{id}")
    public ResponseEntity<Void> excluir(@PathVariable("id") Long id) {
        log.info("ExemploController.excluir({})", id);
        exemploService.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping(path = CAMINHO_RESUMO_PUBLICO, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Long> contarAtivos() {
        log.info("ExemploController.contarAtivos()");
        return ResponseEntity.ok(exemploService.contarAtivos());
    }
}
