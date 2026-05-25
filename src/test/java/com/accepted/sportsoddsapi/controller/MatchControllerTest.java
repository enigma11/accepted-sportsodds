package com.accepted.sportsoddsapi.controller;


import com.accepted.sportsoddsapi.domain.Match;
import com.accepted.sportsoddsapi.domain.Sport;
import com.accepted.sportsoddsapi.service.MatchService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class MatchControllerTest {

    private MockMvc mockMvc;

    @Mock
    private MatchService matchService;

    @InjectMocks
    private MatchController matchController;

    private ObjectMapper objectMapper;
    private Match sampleMatch;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(matchController).build();

        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule()); // Enables proper handling of LocalDate/LocalTime

        sampleMatch = Match.builder()
                .id(1L)
                .description("OSFP-PAO")
                .matchDate(LocalDate.of(2021, 3, 31))
                .matchTime(LocalTime.of(12, 0))
                .teamA("OSFP")
                .teamB("PAO")
                .sport(Sport.FOOTBALL)
                .build();
    }

    @Test
    void getAllMatches_ShouldReturnListOfMatchesAndStatus200() throws Exception {
        List<Match> matches = Arrays.asList(sampleMatch);
        when(matchService.getAllMatches()).thenReturn(matches);

        MvcResult result = mockMvc.perform(get("/api/matches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].description").value("OSFP-PAO"))
                .andReturn();

        String responseBody = result.getResponse().getContentAsString();
        assertThat(responseBody).contains("OSFP-PAO");
        verify(matchService, times(1)).getAllMatches();
    }

    @Test
    void getMatchById_ShouldReturnMatchAndStatus200() throws Exception {
        when(matchService.getMatchById(1L)).thenReturn(sampleMatch);

        mockMvc.perform(get("/api/matches/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.description").value("OSFP-PAO"))
                .andExpect(jsonPath("$.sport").value(Sport.FOOTBALL.getName()));

        verify(matchService, times(1)).getMatchById(1L);
    }

    @Test
    void createMatch_ShouldReturnSavedMatchAndStatus21Created() throws Exception {
        when(matchService.createMatch(any(Match.class))).thenReturn(sampleMatch);

        mockMvc.perform(post("/api/matches")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleMatch)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.description").value("OSFP-PAO"));

        verify(matchService, times(1)).createMatch(any(Match.class));
    }

    @Test
    void updateMatch_ShouldReturnUpdatedMatchAndStatus200() throws Exception {
        Match updatedMatch = Match.builder()
                .id(1L)
                .description("OSFP-PAO Updated")
                .sport(Sport.FOOTBALL)
                .build();

        when(matchService.updateMatch(eq(1L), any(Match.class))).thenReturn(updatedMatch);

        mockMvc.perform(put("/api/matches/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedMatch)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("OSFP-PAO Updated"));

        verify(matchService, times(1)).updateMatch(eq(1L), any(Match.class));
    }

    @Test
    void deleteMatch_ShouldReturnStatus204NoContent() throws Exception {
        doNothing().when(matchService).deleteMatch(1L);

        mockMvc.perform(delete("/api/matches/1"))
                .andExpect(status().isNoContent());

        verify(matchService, times(1)).deleteMatch(1L);
    }

    @Test
    void getMatchById_ShouldPassUpResponseStatusException_WhenServiceThrows404() throws Exception {
        // Mock the service layer throwing a ResponseStatusException (or a custom EntityNotFoundException)
        when(matchService.getMatchById(99L))
                .thenThrow(new ResponseStatusException(NOT_FOUND, "Match not found"));

        mockMvc.perform(get("/api/matches/99"))
                .andExpect(status().isNotFound());

        verify(matchService, times(1)).getMatchById(99L);
    }

    @Test
    void createMatch_ShouldPassUpResponseStatusException_WhenServiceThrows409Conflict() throws Exception {
        when(matchService.createMatch(any(Match.class)))
                .thenThrow(new ResponseStatusException(CONFLICT, "Duplicate Match detected"));

        mockMvc.perform(post("/api/matches")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleMatch)))
                .andExpect(status().isConflict());

        verify(matchService, times(1)).createMatch(any(Match.class));
    }

    @Test
    void getMatchById_ShouldReturn400BadRequest_WhenIdTypeIsInvalid() throws Exception {
        // Pass alphabetic characters where a Long numerical ID sequence is expected
        mockMvc.perform(get("/api/matches/abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(matchService);
    }

    @Test
    void createMatch_ShouldEnforceJsonFormattingPatterns() throws Exception {
        when(matchService.createMatch(any(Match.class))).thenReturn(sampleMatch);

        MvcResult result = mockMvc.perform(post("/api/matches")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleMatch)))
                .andExpect(status().isCreated())
                // Verifies that @JsonFormat(pattern = "dd/MM/yyyy") is respected on output
                .andExpect(jsonPath("$.matchDate").value("31/03/2021"))
                // Verifies that @JsonFormat(pattern = "HH:mm") is respected on output
                .andExpect(jsonPath("$.matchTime").value("12:00"))
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).contains("31/03/2021");
    }
}