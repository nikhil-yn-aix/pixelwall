package dev.pixelwall.leaderboard;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations.TypedTuple;
import org.springframework.stereotype.Repository;

@Repository
public class LeaderboardRepository {

    private static final String SCORES_KEY = "pixelwall:scores";

    private final StringRedisTemplate redis;

    public LeaderboardRepository(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public void increment(String user) {
        redis.opsForZSet().incrementScore(SCORES_KEY, user, 1);
    }

    public List<LeaderboardEntry> top(int limit) {
        Set<TypedTuple<String>> tuples = redis.opsForZSet().reverseRangeWithScores(SCORES_KEY, 0, limit - 1);
        if (tuples == null) {
            return List.of();
        }
        return tuples.stream()
                .map(tuple -> new LeaderboardEntry(tuple.getValue(), tuple.getScore() == null ? 0 : tuple.getScore().longValue()))
                .toList();
    }

    /** Rank 1 is the top painter. Empty when the user has never scored. */
    public Optional<Standing> standing(String user) {
        Double score = redis.opsForZSet().score(SCORES_KEY, user);
        Long rank = redis.opsForZSet().reverseRank(SCORES_KEY, user);
        if (score == null || rank == null) {
            return Optional.empty();
        }
        return Optional.of(new Standing(rank + 1, score.longValue()));
    }
}
