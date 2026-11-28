package com.finanz.repository;

import com.finanz.entity.SavingGoal;
import com.finanz.entity.enums.GoalStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SavingGoalRepository extends JpaRepository<SavingGoal, Long> {

    List<SavingGoal> findByUserIdOrderByFechaLimiteAsc(Long userId);

    Optional<SavingGoal> findByIdAndUserId(Long id, Long userId);

    /**
     * Igual que findByIdAndUserId, pero bloquea la fila de la meta (SELECT ... FOR UPDATE) hasta que termine
     * la transacción. Así dos aportes simultáneos no pueden pasar ambos la validación y superar la meta.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from SavingGoal g where g.id = :id and g.user.id = :userId")
    Optional<SavingGoal> findByIdAndUserIdForUpdate(@Param("id") Long id, @Param("userId") Long userId);

    long countByEstado(GoalStatus estado);
}
