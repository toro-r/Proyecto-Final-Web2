package com.finanz.repository;

import com.finanz.entity.GoalContribution;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface GoalContributionRepository extends JpaRepository<GoalContribution, Long> {

    List<GoalContribution> findByGoalIdOrderByFechaDescIdDesc(Long goalId);

    @Query("select coalesce(sum(c.monto), 0) from GoalContribution c where c.goal.id = :goalId")
    BigDecimal sumByGoal(@Param("goalId") Long goalId);

    Optional<GoalContribution> findByIdAndGoalId(Long id, Long goalId);
}
