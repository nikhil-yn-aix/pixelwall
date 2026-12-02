package dev.pixelwall.leaderboard;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class LeaderboardController {

    private static final int TOP_SIZE = 10;

    private final LeaderboardRepository repository;

    public LeaderboardController(LeaderboardRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/api/leaderboard")
    public List<LeaderboardEntry> leaderboard() {
        return repository.top(TOP_SIZE);
    }

    /** Called by canvas-service only. The gateway has no route to /internal. */
    @GetMapping("/internal/rank/{user}")
    public Standing rank(@PathVariable String user) {
        return repository.standing(user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "no score yet"));
    }
}
