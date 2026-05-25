package com.accepted.sportsoddsapi.service;

import com.accepted.sportsoddsapi.domain.Match;
import com.accepted.sportsoddsapi.domain.MatchOdds;
import com.accepted.sportsoddsapi.repositories.MatchOddsRepository;
import com.accepted.sportsoddsapi.repositories.MatchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MatchOddsService {

    private final MatchOddsRepository matchOddsRepository;
    private final MatchRepository matchRepository;

    public List<MatchOdds> getAllOdds() {
        return matchOddsRepository.findAll();
    }

    public MatchOdds getOddsById(Long id) {
        return matchOddsRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("MatchOdds not found with id: " + id));
    }

    @Transactional
    public MatchOdds createOdds(Long matchId, MatchOdds matchOdds) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new RuntimeException("Match not found with id: " + matchId));
        matchOdds.setMatch(match);
        return matchOddsRepository.save(matchOdds);
    }

    @Transactional
    public MatchOdds updateOdds(Long id, MatchOdds oddsDetails) {
        MatchOdds existingOdds = getOddsById(id);
        existingOdds.setSpecifier(oddsDetails.getSpecifier());
        existingOdds.setOdd(oddsDetails.getOdd());
        return matchOddsRepository.save(existingOdds);
    }

    @Transactional
    public void deleteOdds(Long id) {
        if (!matchOddsRepository.existsById(id)) {
            throw new MatchNotFoundException("MatchOdds not found with id: " + id);
        }
        matchOddsRepository.deleteById(id);
    }
}