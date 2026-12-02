package dev.pixelwall.canvas;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class ClientConfigTest {

    @Test
    void buildsLeaderboardClientFromAnyBuilder() {
        RestClient client = new ClientConfig().leaderboardRestClient(RestClient.builder(),
                new CanvasProperties(32, 5, "http://leaderboard-service"));

        assertThat(client).isNotNull();
    }
}
