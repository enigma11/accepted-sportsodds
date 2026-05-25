package com.accepted.sportsoddsapi.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.accepted.sportsoddsapi.domain.Match;
import com.accepted.sportsoddsapi.domain.MatchOdds;
import com.accepted.sportsoddsapi.service.MatchOddsService;
import com.fasterxml.jackson.databind.ObjectMapper;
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

import java.util.Arrays;
import java.util.List;

@ExtendWith(MockitoExtension.class)
class MatchOddsControllerTest {

    private MockMvc mockMvc;

    @Mock
    private MatchOddsService matchOddsService;

    @InjectMocks
    private MatchOddsController matchOddsController;

    private ObjectMapper objectMapper;
    private MatchOdds sampleOdds;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(matchOddsController).build();
        objectMapper = new ObjectMapper();

        Match mockMatch = Match.builder().id(1L).build();
        sampleOdds = MatchOdds.builder()
                .id(100L)
                .match(mockMatch)
                .specifier("X")
                .odd(1.5)
                .build();
    }

    @Test
    void getAllOdds_ShouldReturnListOfOddsAndStatus200() throws Exception {
        List<MatchOdds> oddsList = Arrays.asList(sampleOdds);
        when(matchOddsService.getAllOdds()).thenReturn(oddsList);

        MvcResult result = mockMvc.perform(get("/api/odds"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").value(100))
                .andExpect(jsonPath("$[0].specifier").value("X"))
                .andExpect(jsonPath("$[0].odd").value(1.5))
                .andReturn();

        String responseBody = result.getResponse().getContentAsString();
        assertThat(responseBody).contains("specifier");
        verify(matchOddsService, times(1)).getAllOdds();
    }

    @Test
    void getOddsById_ShouldReturnOddsAndStatus200() throws Exception {
        when(matchOddsService.getOddsById(100L)).thenReturn(sampleOdds);

        mockMvc.perform(get("/api/odds/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.specifier").value("X"))
                .andExpect(jsonPath("$.odd").value(1.5));

        verify(matchOddsService, times(1)).getOddsById(100L);
    }

    @Test
    void createOdds_ShouldReturnSavedOddsAndStatus201Created() throws Exception {
        when(matchOddsService.createOdds(eq(1L), any(MatchOdds.class))).thenReturn(sampleOdds);

        mockMvc.perform(post("/api/odds/match/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleOdds)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.specifier").value("X"));

        verify(matchOddsService, times(1)).createOdds(eq(1L), any(MatchOdds.class));
    }

    @Test
    void updateOdds_ShouldReturnUpdatedOddsAndStatus200() throws Exception {
        MatchOdds updatedOdds = MatchOdds.builder()
                .id(100L)
                .specifier("1")
                .odd(2.1)
                .build();

        when(matchOddsService.updateOdds(eq(100L), any(MatchOdds.class))).thenReturn(updatedOdds);

        mockMvc.perform(put("/api/odds/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedOdds)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.specifier").value("1"))
                .andExpect(jsonPath("$.odd").value(2.1));

        verify(matchOddsService, times(1)).updateOdds(eq(100L), any(MatchOdds.class));
    }

    @Test
    void deleteOdds_ShouldReturnStatus204NoContent() throws Exception {
        doNothing().when(matchOddsService).deleteOdds(100L);

        mockMvc.perform(delete("/api/odds/100"))
                .andExpect(status().isNoContent());

        verify(matchOddsService, times(1)).deleteOdds(100L);
    }
}