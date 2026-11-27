package com.finanz.repository;

import com.finanz.entity.Budget;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BudgetRepository extends JpaRepository<Budget, Long> {

    List<Budget> findByUserIdAndPeriodoAnioAndPeriodoMes(Long userId, Integer anio, Integer mes);

    Optional<Budget> findByIdAndUserId(Long id, Long userId);

    boolean existsByUserIdAndPeriodoAnioAndPeriodoMesAndCategoryId(Long userId, Integer anio, Integer mes, Long categoryId);

    boolean existsByUserIdAndPeriodoAnioAndPeriodoMesAndCategoryIsNull(Long userId, Integer anio, Integer mes);

    boolean existsByCategoryId(Long categoryId);
}
