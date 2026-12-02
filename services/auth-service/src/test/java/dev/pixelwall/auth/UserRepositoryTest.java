package dev.pixelwall.auth;

import static org.assertj.core.api.Assertions.assertThat;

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
class UserRepositoryTest {

    static GenericContainer<?> valkey = new GenericContainer<>("valkey/valkey:8-alpine").withExposedPorts(6379);
    static LettuceConnectionFactory connectionFactory;
    static UserRepository repository;

    @BeforeAll
    static void start() {
        valkey.start();
        connectionFactory = new LettuceConnectionFactory(
                new RedisStandaloneConfiguration(valkey.getHost(), valkey.getMappedPort(6379)));
        connectionFactory.afterPropertiesSet();
        StringRedisTemplate template = new StringRedisTemplate(connectionFactory);
        template.afterPropertiesSet();
        repository = new UserRepository(template);
    }

    @AfterAll
    static void stop() {
        connectionFactory.destroy();
        valkey.stop();
    }

    @Test
    void createsAndFindsUserCaseInsensitively() {
        String name = "User" + UUID.randomUUID().toString().substring(0, 8);

        assertThat(repository.create(name, "hash-1")).isTrue();

        assertThat(repository.find(name.toUpperCase())).contains(new UserRepository.User(name, "hash-1"));
    }

    @Test
    void secondRegistrationOfSameNameFails() {
        String name = "dup" + UUID.randomUUID().toString().substring(0, 8);

        assertThat(repository.create(name, "hash-1")).isTrue();
        assertThat(repository.create(name.toUpperCase(), "hash-2")).isFalse();
        assertThat(repository.find(name)).map(UserRepository.User::passwordHash).contains("hash-1");
    }

    @Test
    void unknownUserIsEmpty() {
        assertThat(repository.find("nobody" + UUID.randomUUID())).isEmpty();
    }
}
