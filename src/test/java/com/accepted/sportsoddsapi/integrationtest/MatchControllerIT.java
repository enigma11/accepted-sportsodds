package com.accepted.sportsoddsapi.integrationtest;

import com.accepted.sportsoddsapi.domain.Match;
import com.accepted.sportsoddsapi.domain.Sport;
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

import static com.accepted.sportsoddsapi.domain.Sport.BASKETBALL;
import static com.accepted.sportsoddsapi.domain.Sport.FOOTBALL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.testcontainers.utility.Base58.randomString;

class MatchControllerIT extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MatchRepository matchRepository;

    @BeforeEach
    void cleanDatabase() {
        matchRepository.deleteAll();
    }

    @Test
    void createMatch_ShouldSaveToPostgresContainer() throws Exception {
        Match matchRequest = someMatch("OSFP-PAO", "OSFP", "PAO", FOOTBALL);

        mockMvc.perform(post("/api/matches")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(matchRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.description").value("OSFP-PAO"))
                .andExpect(jsonPath("$.sport").value(FOOTBALL.getName()));

        // Directly verify data exists in the test container database
        List<Match> savedMatches = matchRepository.findAll();
        assertThat(savedMatches).hasSize(1);
        assertThat(savedMatches.get(0).getDescription()).isEqualTo("OSFP-PAO");
    }

    @Test
    void getMatchById_ShouldReturnMatchFromDatabase() throws Exception {
        Match persistedMatch = matchRepository.save(someMatch("OSFP-PAO", "OSFP", "PAO", FOOTBALL));

        mockMvc.perform(get("/api/matches/" + persistedMatch.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("OSFP-PAO"))
                .andExpect(jsonPath("$.sport").value(FOOTBALL.getName()));
    }

    @Test
    void getAllMatches_ShouldReturnAllRecordsFromDatabase() throws Exception {
        Match someMatch1 = someMatch(someString(), someString(), someString(), FOOTBALL);
        Match someMatch2 = someMatch(someString(), someString(), someString(), BASKETBALL);
        matchRepository.save(someMatch1);
        matchRepository.save(someMatch2);

        mockMvc.perform(get("/api/matches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].description").value(someMatch1.getDescription()))
                .andExpect(jsonPath("$[1].description").value(someMatch2.getDescription()));
    }

    @Test
    void updateMatch_ShouldModifyExistingRecordInDatabase() throws Exception {
        Match originalMatch = matchRepository.save(someMatch("Old Description", "OSFP", "PAO", FOOTBALL));

        Match updatePayload = Match.builder()
                .description("OSFP-PAO Updated")
                .matchDate(LocalDate.of(2021, 3, 31))
                .matchTime(LocalTime.of(15, 30)) // Updated time
                .teamA("OSFP")
                .teamB("PAO")
                .sport(FOOTBALL)
                .build();

        mockMvc.perform(put("/api/matches/" + originalMatch.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("OSFP-PAO Updated"))
                .andExpect(jsonPath("$.matchTime").value("15:30"));

        Match verifiedMatch = matchRepository.findById(originalMatch.getId()).orElseThrow();
        assertThat(verifiedMatch.getDescription()).isEqualTo("OSFP-PAO Updated");
        assertThat(verifiedMatch.getMatchTime()).isEqualTo(LocalTime.of(15, 30));
    }

    @Test
    void deleteMatch_ShouldRemoveRecordFromDatabase() throws Exception {
        Match matchToDelete = matchRepository.save(someMatch(someString(), someString(), someString(), FOOTBALL));

        mockMvc.perform(delete("/api/matches/" + matchToDelete.getId()))
                .andExpect(status().isNoContent());

        assertThat(matchRepository.findById(matchToDelete.getId())).isEmpty();
    }

    @Test
    void getMatchById_ShouldReturn404_WhenMatchDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/matches/99999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void createMatch_ShouldReturn409Conflict_WhenMatchIsDuplicate() throws Exception {
        // 1. Save an initial match to the database container
        Match originalMatch = someMatch("OSFP-PAO First", "OSFP", "PAO", FOOTBALL);
        matchRepository.save(originalMatch);

        // 2. Prepare an identical match payload (Same Team A, Team B, and Date)
        Match duplicateRequest = Match.builder()
                .description("OSFP-PAO Second Attempt")
                .matchDate(originalMatch.getMatchDate()) // Crucial: matches UK constraint
                .matchTime(LocalTime.of(20, 45))
                .teamA("OSFP")
                .teamB("PAO")
                .sport(FOOTBALL)
                .build();

        // 3. Post the duplicate payload and expect a 409 Conflict
        mockMvc.perform(post("/api/matches")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicateRequest)))
                .andExpect(status().isConflict());

        // Confirm that the database rejected the write and only contains 1 record
        assertThat(matchRepository.findAll()).hasSize(1);
    }

    @Test
    void createMatch_ShouldAllowSameTeamsOnDifferentDates() throws Exception {
        Match matchDayOne = someMatch("Leg 1", "OSFP", "PAO", FOOTBALL);
        matchRepository.save(matchDayOne);

        // Modify the date for the second fixture
        Match matchDayTwo = Match.builder()
                .description("Leg 2")
                .matchDate(matchDayOne.getMatchDate().plusDays(7)) // Different Date
                .matchTime(LocalTime.of(19, 0))
                .teamA("OSFP")
                .teamB("PAO")
                .sport(FOOTBALL)
                .build();

        mockMvc.perform(post("/api/matches")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(matchDayTwo)))
                .andExpect(status().isCreated());

        assertThat(matchRepository.findAll()).hasSize(2);
    }

    @Test
    void updateMatch_ShouldReturn404_WhenTargetIdDoesNotExist() throws Exception {
        Match updatePayload = someMatch("Ghost Match Update", "TeamX", "TeamY", BASKETBALL);

        mockMvc.perform(put("/api/matches/9999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePayload)))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteMatch_ShouldReturn404_WhenTargetIdDoesNotExist() throws Exception {
        mockMvc.perform(delete("/api/matches/9999"))
                .andExpect(status().isNotFound());
    }

    private static Match someMatch(String description, String teamA, String teamB, Sport sport) {
        return Match.builder()
                .description(description)
                .matchDate(LocalDate.of(2021, 3, 31))
                .matchTime(LocalTime.of(12, 0))
                .teamA(teamA)
                .teamB(teamB)
                .sport(sport)
                .build();
    }

    private static String someString() {
        return randomString(10);
    }
}