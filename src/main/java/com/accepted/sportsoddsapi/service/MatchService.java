package com.accepted.sportsoddsapi.service;

import com.accepted.sportsoddsapi.domain.Match;
import com.accepted.sportsoddsapi.repositories.MatchRepository;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static java.lang.String.format;

@Service
@AllArgsConstructor
public class MatchService {

    private final MatchRepository matchRepository;

    public List<Match> getAllMatches() {
        return matchRepository.findAll();
    }

    public Match getMatchById(Long id) {
        return matchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Match not found with id: " + id));
    }

    @Transactional
    public Match createMatch(Match match) {
        boolean duplicateExists = matchRepository.existsByTeamAAndTeamBAndMatchDate(
                match.getTeamA(),
                match.getTeamB(),
                match.getMatchDate()
        );

        if (duplicateExists) {
            throw new DuplicateMatchException(format("A match between teams %s and %s already exists on this date.",
                    match.getTeamA(), match.getTeamB()));
        }

        return matchRepository.save(match);
    }

    @Transactional
    public Match updateMatch(Long id, Match matchDetails) {
        Match match = getMatchById(id);
        match.setDescription(matchDetails.getDescription());
        match.setMatchDate(matchDetails.getMatchDate());
        match.setMatchTime(matchDetails.getMatchTime());
        match.setTeamA(matchDetails.getTeamA());
        match.setTeamB(matchDetails.getTeamB());
        match.setSport(matchDetails.getSport());
        return matchRepository.save(match);
    }

    @Transactional
    public void deleteMatch(Long id) {
        if (!matchRepository.existsById(id)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Cannot delete. Match with ID " + id + " does not exist."
            );
        }
        matchRepository.deleteById(id);
    }
}