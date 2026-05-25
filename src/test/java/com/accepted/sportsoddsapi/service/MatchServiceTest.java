package com.accepted.sportsoddsapi.service;


import com.accepted.sportsoddsapi.domain.Match;
import com.accepted.sportsoddsapi.domain.Sport;
import com.accepted.sportsoddsapi.repositories.MatchRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchServiceTest {

    public static final String TEAM_A = "OSFP";
    public static final String TEAM_B = "PAO";
    @Mock
    private MatchRepository matchRepository;

    @InjectMocks
    private MatchService matchService;
    private Match testMatch;

    @BeforeEach
    void setUp() {
        testMatch = Match.builder()
                .id(1L)
                .description("OSFP-PAO")
                .matchDate(LocalDate.of(2021, 3, 31))
                .matchTime(LocalTime.of(12, 0))
                .teamA(TEAM_A)
                .teamB(TEAM_B)
                .sport(Sport.FOOTBALL)
                .build();
    }

    @Test
    void createMatch_ShouldReturnSavedMatch() {
        when(matchRepository.save(any(Match.class))).thenReturn(testMatch);

        Match savedMatch = matchService.createMatch(testMatch);

        assertThat(savedMatch).isNotNull();
        assertThat(savedMatch.getDescription()).isEqualTo("OSFP-PAO");
        verify(matchRepository, times(1)).save(testMatch);
    }

    @Test
    void createMatch_ShouldThrowDuplicateMatchForExistingFixture() {
        when(matchRepository.existsByTeamAAndTeamBAndMatchDate(anyString(), anyString(), any())).thenReturn(true);

        assertThatThrownBy(() -> matchService.createMatch(testMatch))
                .isInstanceOf(DuplicateMatchException.class)
                .hasMessage("A match between teams " + TEAM_A + " and " + TEAM_B + " already exists on this date.");
    }

    @Test
    void getMatchById_ShouldReturnMatch() {
        when(matchRepository.findById(1L)).thenReturn(Optional.of(testMatch));

        Match foundMatch = matchService.getMatchById(1L);

        assertThat(foundMatch.getTeamA()).isEqualTo("OSFP");
        verify(matchRepository, times(1)).findById(1L);
    }
}