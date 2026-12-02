package dev.pixelwall.canvas;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/** The synchronous call between services: ask leaderboard-service where a painter stands. */
@Component
public class LeaderboardClient {

    private static final Logger log = LoggerFactory.getLogger(LeaderboardClient.class);

    private final RestClient restClient;

    public LeaderboardClient(RestClient leaderboardRestClient) {
        this.restClient = leaderboardRestClient;
    }

    /** Empty when the painter has no score yet or leaderboard-service did not answer. */
    public Optional<Standing> standing(String user) {
        try {
            return Optional.ofNullable(restClient.get()
                    .uri("/internal/rank/{user}", user)
                    .retrieve()
                    .body(Standing.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RuntimeException e) {
            // Includes RestClientException and the load balancer's "no instances available".
            log.warn("Leaderboard unavailable, painting without a rank: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
