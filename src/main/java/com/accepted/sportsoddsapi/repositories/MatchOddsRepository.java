package com.accepted.sportsoddsapi.repositories;

import com.accepted.sportsoddsapi.domain.MatchOdds;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MatchOddsRepository extends JpaRepository<MatchOdds, Long> {
}