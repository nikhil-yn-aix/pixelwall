package dev.pixelwall.leaderboard;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class LeaderboardControllerTest {

    @Mock
    LeaderboardRepository repository;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new LeaderboardController(repository))
                .addFilters(new ServedByFilter())
                .build();
    }

    @Test
    void returnsTopEntriesWithServedByHeader() throws Exception {
        when(repository.top(10)).thenReturn(List.of(new LeaderboardEntry("Nikhil", 7), new LeaderboardEntry("Praneel", 3)));

        mvc.perform(get("/api/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Served-By"))
                .andExpect(jsonPath("$[0].user").value("Nikhil"))
                .andExpect(jsonPath("$[0].pixels").value(7))
                .andExpect(jsonPath("$[1].user").value("Praneel"));
    }

    @Test
    void returnsRankForKnownPainter() throws Exception {
        when(repository.standing("Nikhil")).thenReturn(Optional.of(new Standing(1, 7)));

        mvc.perform(get("/internal/rank/Nikhil"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rank").value(1))
                .andExpect(jsonPath("$.pixels").value(7));
    }

    @Test
    void rankIsNotFoundForPainterWithoutScore() throws Exception {
        when(repository.standing("Newbie")).thenReturn(Optional.empty());

        mvc.perform(get("/internal/rank/Newbie")).andExpect(status().isNotFound());
    }
}
