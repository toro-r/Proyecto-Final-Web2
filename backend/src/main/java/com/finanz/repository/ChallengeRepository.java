package com.finanz.repository;

import com.finanz.entity.Challenge;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChallengeRepository extends JpaRepository<Challenge, Long> {

    List<Challenge> findByActivoTrueOrderByIdAsc();
}
