package dev.pixelwall.canvas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class LeaderboardClientTest {

    MockRestServiceServer server;
    LeaderboardClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://leaderboard-service");
        server = MockRestServiceServer.bindTo(builder).build();
        client = new LeaderboardClient(builder.build());
    }

    @Test
    void readsStandingFromLeaderboard() {
        server.expect(requestTo("http://leaderboard-service/internal/rank/Nikhil"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"rank\":2,\"pixels\":9}", MediaType.APPLICATION_JSON));

        assertThat(client.standing("Nikhil")).contains(new Standing(2, 9));
        server.verify();
    }

    @Test
    void emptyWhenPainterHasNoScoreYet() {
        server.expect(requestTo("http://leaderboard-service/internal/rank/Newbie")).andRespond(withResourceNotFound());

        assertThat(client.standing("Newbie")).isEmpty();
    }

    @Test
    void emptyWhenLeaderboardFails() {
        server.expect(requestTo("http://leaderboard-service/internal/rank/Nikhil")).andRespond(withServerError());

        assertThat(client.standing("Nikhil")).isEmpty();
    }

    @Test
    void emptyWhenLeaderboardIsUnreachable() {
        LeaderboardClient unreachable = new LeaderboardClient(RestClient.builder().baseUrl("http://localhost:1").build());

        assertThat(unreachable.standing("Nikhil")).isEmpty();
    }
}
