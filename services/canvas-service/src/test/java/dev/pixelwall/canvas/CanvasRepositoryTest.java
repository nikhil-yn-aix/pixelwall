package dev.pixelwall.canvas;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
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
class CanvasRepositoryTest {

    static GenericContainer<?> valkey = new GenericContainer<>("valkey/valkey:8-alpine").withExposedPorts(6379);
    static LettuceConnectionFactory connectionFactory;
    static CanvasRepository repository;

    @BeforeAll
    static void start() {
        valkey.start();
        connectionFactory = new LettuceConnectionFactory(
                new RedisStandaloneConfiguration(valkey.getHost(), valkey.getMappedPort(6379)));
        connectionFactory.afterPropertiesSet();
        StringRedisTemplate template = new StringRedisTemplate(connectionFactory);
        template.afterPropertiesSet();
        repository = new CanvasRepository(template);
    }

    @AfterAll
    static void stop() {
        connectionFactory.destroy();
        valkey.stop();
    }

    @Test
    void storesAndReadsPixels() {
        repository.paint(7, 9, "#0000EA");
        repository.paint(7, 9, "#E50000");

        Map<String, String> pixels = repository.pixels();

        assertThat(pixels).containsEntry("7:9", "#E50000");
    }

    @Test
    void cooldownAllowsOnlyOnePaintPerWindow() {
        String user = UUID.randomUUID().toString();

        assertThat(repository.startCooldown(user, 30)).isTrue();
        assertThat(repository.startCooldown(user, 30)).isFalse();
        assertThat(repository.cooldownRemaining(user)).isBetween(1L, 30L);
    }

    @Test
    void cooldownRemainingIsZeroForUnknownUser() {
        assertThat(repository.cooldownRemaining(UUID.randomUUID().toString())).isZero();
    }
}
