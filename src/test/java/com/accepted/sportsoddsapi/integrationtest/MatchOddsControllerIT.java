package com.accepted.sportsoddsapi.integrationtest;


import com.accepted.sportsoddsapi.domain.Match;
import com.accepted.sportsoddsapi.domain.MatchOdds;
import com.accepted.sportsoddsapi.domain.Sport;
import com.accepted.sportsoddsapi.repositories.MatchOddsRepository;
import com.accepted.sportsoddsapi.repositories.MatchRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MatchOddsControllerIT extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private MatchOddsRepository matchOddsRepository;

    private Match savedMatch;

    @BeforeEach
    void cleanAndSetupDatabase() {
        matchOddsRepository.deleteAll();
        matchRepository.deleteAll();

        // Create a root match to attach odds to during the CRUD tests
        Match match = Match.builder()
                .description("OSFP-PAO")
                .matchDate(LocalDate.of(2021, 3, 31))
                .matchTime(LocalTime.of(12, 0))
                .teamA("OSFP")
                .teamB("PAO")
                .sport(Sport.FOOTBALL)
                .build();
        savedMatch = matchRepository.save(match);
    }

    @Test
    void createOdds_ShouldPersistOddsInPostgresContainer() throws Exception {
        MatchOdds oddsRequest = MatchOdds.builder()
                .specifier("X")
                .odd(1.5)
                .build();

        mockMvc.perform(post("/api/odds/match/" + savedMatch.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(oddsRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.specifier").value("X"))
                .andExpect(jsonPath("$.odd").value(1.5));

        List<MatchOdds> databaseOdds = matchOddsRepository.findAll();
        assertThat(databaseOdds).hasSize(1);
        assertThat(databaseOdds.get(0).getSpecifier()).isEqualTo("X");
    }

    @Test
    void getOddsById_ShouldReturnValidData() throws Exception {
        MatchOdds odds = MatchOdds.builder().match(savedMatch).specifier("1").odd(1.8).build();
        MatchOdds persisted = matchOddsRepository.save(odds);

        mockMvc.perform(get("/api/odds/" + persisted.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.specifier").value("1"))
                .andExpect(jsonPath("$.odd").value(1.8));
    }

    @Test
    void updateOdds_ShouldModifyDatabaseRecord() throws Exception {
        MatchOdds odds = MatchOdds.builder().match(savedMatch).specifier("2").odd(3.4).build();
        MatchOdds persisted = matchOddsRepository.save(odds);

        MatchOdds updatePayload = MatchOdds.builder().specifier("X").odd(2.2).build();

        mockMvc.perform(put("/api/odds/" + persisted.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.specifier").value("X"))
                .andExpect(jsonPath("$.odd").value(2.2));

        MatchOdds verifiedOdds = matchOddsRepository.findById(persisted.getId()).orElseThrow();
        assertThat(verifiedOdds.getSpecifier()).isEqualTo("X");
        assertThat(verifiedOdds.getOdd()).isEqualTo(2.2);
    }

    @Test
    void deleteOdds_ShouldRemoveRecordFromDatabase() throws Exception {
        MatchOdds odds = MatchOdds.builder().match(savedMatch).specifier("1").odd(1.2).build();
        MatchOdds persisted = matchOddsRepository.save(odds);

        mockMvc.perform(delete("/api/odds/" + persisted.getId()))
                .andExpect(status().isNoContent());

        assertThat(matchOddsRepository.findById(persisted.getId())).isEmpty();
    }
}