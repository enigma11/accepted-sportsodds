package com.accepted.sportsoddsapi.service;

import com.accepted.sportsoddsapi.domain.Match;
import com.accepted.sportsoddsapi.domain.MatchOdds;
import com.accepted.sportsoddsapi.repositories.MatchOddsRepository;
import com.accepted.sportsoddsapi.repositories.MatchRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchOddsServiceTest {

    @Mock
    private MatchOddsRepository matchOddsRepository;

    @Mock
    private MatchRepository matchRepository;

    @InjectMocks
    private MatchOddsService matchOddsService;

    private Match sampleMatch;
    private MatchOdds sampleOdds;

    @BeforeEach
    void setUp() {
        sampleMatch = Match.builder().id(1L).description("OSFP-PAO").build();
        sampleOdds = MatchOdds.builder().id(1L).match(sampleMatch).specifier("X").odd(1.5).build();
    }

    @Test
    void createOdds_ShouldReturnSavedOdds_WhenMatchExists() {
        when(matchRepository.findById(1L)).thenReturn(Optional.of(sampleMatch));
        when(matchOddsRepository.save(any(MatchOdds.class))).thenReturn(sampleOdds);

        MatchOdds savedOdds = matchOddsService.createOdds(1L, sampleOdds);

        assertThat(savedOdds).isNotNull();
        assertThat(savedOdds.getSpecifier()).isEqualTo("X");
        assertThat(savedOdds.getOdd()).isEqualTo(1.5);
        verify(matchOddsRepository, times(1)).save(sampleOdds);
    }

    @Test
    void createOdds_ShouldThrowException_WhenMatchDoesNotExist() {
        when(matchRepository.findById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> matchOddsService.createOdds(2L, sampleOdds))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Match not found with id: 2");

        verify(matchOddsRepository, never()).save(any(MatchOdds.class));
    }

    @Test
    void getOddsById_ShouldReturnOdds_WhenIdExists() {
        when(matchOddsRepository.findById(1L)).thenReturn(Optional.of(sampleOdds));

        MatchOdds foundOdds = matchOddsService.getOddsById(1L);

        assertThat(foundOdds.getSpecifier()).isEqualTo("X");
        verify(matchOddsRepository, times(1)).findById(1L);
    }

    @Test
    void updateOdds_ShouldModifyAndSave_WhenOddsExist() {
        MatchOdds updatedDetails = MatchOdds.builder().specifier("1").odd(2.1).build();
        when(matchOddsRepository.findById(1L)).thenReturn(Optional.of(sampleOdds));
        when(matchOddsRepository.save(any(MatchOdds.class))).thenReturn(sampleOdds);

        MatchOdds updatedResult = matchOddsService.updateOdds(1L, updatedDetails);

        assertThat(updatedResult.getSpecifier()).isEqualTo("1");
        assertThat(updatedResult.getOdd()).isEqualTo(2.1);
        verify(matchOddsRepository, times(1)).save(sampleOdds);
    }

    @Test
    void deleteOdds_ShouldInvokeDelete_WhenIdExists() {
        when(matchOddsRepository.existsById(1L)).thenReturn(true);
        doNothing().when(matchOddsRepository).deleteById(1L);

        matchOddsService.deleteOdds(1L);

        verify(matchOddsRepository, times(1)).deleteById(1L);
    }
}