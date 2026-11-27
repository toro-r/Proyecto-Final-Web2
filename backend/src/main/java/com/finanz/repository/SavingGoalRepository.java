package com.finanz.repository;

import com.finanz.entity.SavingGoal;
import com.finanz.entity.enums.GoalStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SavingGoalRepository extends JpaRepository<SavingGoal, Long> {

    List<SavingGoal> findByUserIdOrderByFechaLimiteAsc(Long userId);

    Optional<SavingGoal> findByIdAndUserId(Long id, Long userId);

    long countByEstado(GoalStatus estado);
}
