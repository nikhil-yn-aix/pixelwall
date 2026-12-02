package dev.pixelwall.leaderboard;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
class LeaderboardRepositoryTest {

    static GenericContainer<?> valkey = new GenericContainer<>("valkey/valkey:8-alpine").withExposedPorts(6379);
    static LettuceConnectionFactory connectionFactory;
    static LeaderboardRepository repository;

    @BeforeAll
    static void start() {
        valkey.start();
        connectionFactory = new LettuceConnectionFactory(
                new RedisStandaloneConfiguration(valkey.getHost(), valkey.getMappedPort(6379)));
        connectionFactory.afterPropertiesSet();
        StringRedisTemplate template = new StringRedisTemplate(connectionFactory);
        template.afterPropertiesSet();
        repository = new LeaderboardRepository(template);
    }

    @AfterAll
    static void stop() {
        connectionFactory.destroy();
        valkey.stop();
    }

    @Test
    void ranksUsersByPixelCount() {
        repository.increment("alice");
        repository.increment("bob");
        repository.increment("bob");
        repository.increment("bob");
        repository.increment("alice");

        List<LeaderboardEntry> top = repository.top(10);

        assertThat(top.get(0)).isEqualTo(new LeaderboardEntry("bob", 3));
        assertThat(top.get(1)).isEqualTo(new LeaderboardEntry("alice", 2));
    }

    @Test
    void limitsResultSize() {
        for (int i = 0; i < 5; i++) {
            repository.increment("limit-user-" + i);
        }

        assertThat(repository.top(2)).hasSize(2);
    }

    @Test
    void standingReportsRankAndPixels() {
        String leader = "leader-" + UUID.randomUUID();
        String chaser = "chaser-" + UUID.randomUUID();
        for (int i = 0; i < 1000; i++) {
            repository.increment(leader);
        }
        repository.increment(chaser);

        assertThat(repository.standing(leader)).contains(new Standing(1, 1000));
        assertThat(repository.standing(chaser)).map(Standing::pixels).contains(1L);
    }

    @Test
    void standingIsEmptyForUnknownUser() {
        assertThat(repository.standing("nobody-" + UUID.randomUUID())).isEmpty();
    }
}
