package api.exemplo.repository;

import java.time.LocalDateTime;
import java.util.Optional;
import lib.exemplo.entidade.Exemplo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Access to the {@link Exemplo} entity, with derived queries and JPQL for filters and bulk updates.
 *
 * <p>The items are reached through {@code Exemplo.itens}, loaded with a join fetch, never through a
 * repository of their own.</p>
 */
@Repository
public interface ExemploRepository extends JpaRepository<Exemplo, Long> {

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);

    long countByAtivoTrue();

    @Query("select e from Exemplo e left join fetch e.itens where e.id = :id")
    Optional<Exemplo> buscarComItensPorId(@Param("id") Long id);

    @Query("select e from Exemplo e"
        + " where (:nome is null or lower(e.nome) like lower(concat('%', :nome, '%')))"
        + " and (:ativo is null or e.ativo = :ativo)")
    Page<Exemplo> buscarPorFiltros(@Param("nome") String nome, @Param("ativo") Boolean ativo, Pageable pageable);

    @Modifying
    @Query("update Exemplo e set e.ativo = false where e.ativo = true and e.dataAtualizacao < :limite")
    int inativarSemAtualizacaoDesde(@Param("limite") LocalDateTime limite);
}
