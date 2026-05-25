package com.accepted.sportsoddsapi.controller;

import com.accepted.sportsoddsapi.domain.MatchOdds;
import com.accepted.sportsoddsapi.service.MatchOddsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/odds")
@RequiredArgsConstructor
public class MatchOddsController {

    private final MatchOddsService matchOddsService;

    @GetMapping
    public List<MatchOdds> getAllOdds() {
        return matchOddsService.getAllOdds();
    }

    @GetMapping("/{id}")
    public MatchOdds getOddsById(@PathVariable Long id) {
        return matchOddsService.getOddsById(id);
    }

    @PostMapping("/match/{matchId}")
    @ResponseStatus(HttpStatus.CREATED)
    public MatchOdds createOdds(@PathVariable Long matchId, @RequestBody MatchOdds matchOdds) {
        return matchOddsService.createOdds(matchId, matchOdds);
    }

    @PutMapping("/{id}")
    public MatchOdds updateOdds(@PathVariable Long id, @RequestBody MatchOdds matchOdds) {
        return matchOddsService.updateOdds(id, matchOdds);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteOdds(@PathVariable Long id) {
        matchOddsService.deleteOdds(id);
    }
}
