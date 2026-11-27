package com.finanz.repository;

import com.finanz.entity.ChallengeParticipation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ChallengeParticipationRepository extends JpaRepository<ChallengeParticipation, Long> {

    List<ChallengeParticipation> findByUserIdOrderByFechaInicioDesc(Long userId);

    Optional<ChallengeParticipation> findByIdAndUserId(Long id, Long userId);

    boolean existsByUserIdAndChallengeIdAndFechaFinGreaterThanEqual(Long userId, Long challengeId, LocalDate fecha);
}
