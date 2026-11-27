package com.finanz.repository;

import com.finanz.dto.stats.CategoryTotal;
import com.finanz.entity.Transaction;
import com.finanz.entity.enums.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long>, JpaSpecificationExecutor<Transaction> {

    Optional<Transaction> findByIdAndUserId(Long id, Long userId);

    boolean existsByCategoryId(Long categoryId);

    @Query("""
            select coalesce(sum(t.monto), 0) from Transaction t
            where t.user.id = :userId and t.tipo = :tipo and t.fecha between :desde and :hasta
            """)
    BigDecimal sumByType(@Param("userId") Long userId,
                         @Param("tipo") TransactionType tipo,
                         @Param("desde") LocalDate desde,
                         @Param("hasta") LocalDate hasta);

    @Query("""
            select coalesce(sum(t.monto), 0) from Transaction t
            where t.user.id = :userId and t.tipo = com.finanz.entity.enums.TransactionType.GASTO
              and t.category.id = :categoryId and t.fecha between :desde and :hasta
            """)
    BigDecimal sumExpensesByCategory(@Param("userId") Long userId,
                                     @Param("categoryId") Long categoryId,
                                     @Param("desde") LocalDate desde,
                                     @Param("hasta") LocalDate hasta);

    @Query("""
            select new com.finanz.dto.stats.CategoryTotal(c.id, c.nombre, c.color, sum(t.monto))
            from Transaction t join t.category c
            where t.user.id = :userId and t.tipo = :tipo and t.fecha between :desde and :hasta
            group by c.id, c.nombre, c.color
            order by sum(t.monto) desc
            """)
    List<CategoryTotal> totalsByCategory(@Param("userId") Long userId,
                                         @Param("tipo") TransactionType tipo,
                                         @Param("desde") LocalDate desde,
                                         @Param("hasta") LocalDate hasta);

    @Query("""
            select extract(year from t.fecha), extract(month from t.fecha), t.tipo, sum(t.monto)
            from Transaction t
            where t.user.id = :userId and t.fecha between :desde and :hasta
            group by extract(year from t.fecha), extract(month from t.fecha), t.tipo
            """)
    List<Object[]> monthlyTotals(@Param("userId") Long userId,
                                 @Param("desde") LocalDate desde,
                                 @Param("hasta") LocalDate hasta);

    List<Transaction> findTop5ByUserIdOrderByFechaDescIdDesc(Long userId);

    /** Solo conteos (sin montos) para las métricas del administrador. */
    @Query("select count(t) from Transaction t where t.fecha between :desde and :hasta")
    long countBetween(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);

    @Query("select count(distinct t.user.id) from Transaction t where t.fecha between :desde and :hasta")
    long countActiveUsersBetween(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);
}
