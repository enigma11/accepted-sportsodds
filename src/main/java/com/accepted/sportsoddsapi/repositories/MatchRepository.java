package com.accepted.sportsoddsapi.repositories;

import com.accepted.sportsoddsapi.domain.Match;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;

public interface MatchRepository extends JpaRepository<Match, Long> {
    boolean existsByTeamAAndTeamBAndMatchDate(String teamA, String teamB, LocalDate matchDate);
}