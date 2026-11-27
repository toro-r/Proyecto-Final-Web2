package com.finanz.repository;

import com.finanz.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    /** Categorías visibles para un usuario: las base más las personales del usuario. */
    @Query("select c from Category c where c.esDefault = true or c.user.id = :userId order by c.tipo, c.nombre")
    List<Category> findVisibleForUser(@Param("userId") Long userId);

    List<Category> findByEsDefaultTrueOrderByTipoAscNombreAsc();

    boolean existsByEsDefaultTrueAndNombreIgnoreCase(String nombre);

    boolean existsByUserIdAndNombreIgnoreCase(Long userId, String nombre);

    long countByEsDefaultTrue();
}
