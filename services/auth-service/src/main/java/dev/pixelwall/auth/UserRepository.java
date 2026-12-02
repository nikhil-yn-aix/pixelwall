package dev.pixelwall.auth;

import java.util.Optional;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

/** Users live in their own Valkey instance, one hash per user, keyed by lower case name. */
@Repository
public class UserRepository {

    private static final String PREFIX = "pixelwall:user:";

    public record User(String username, String passwordHash) {
    }

    private final StringRedisTemplate redis;

    public UserRepository(StringRedisTemplate redis) {
        this.redis = redis;
    }

    /** Returns false when the name is already taken. */
    public boolean create(String username, String passwordHash) {
        String key = PREFIX + username.toLowerCase();
        Boolean created = redis.opsForHash().putIfAbsent(key, "hash", passwordHash);
        if (!Boolean.TRUE.equals(created)) {
            return false;
        }
        redis.opsForHash().put(key, "name", username);
        return true;
    }

    public Optional<User> find(String username) {
        String key = PREFIX + username.toLowerCase();
        Object name = redis.opsForHash().get(key, "name");
        Object hash = redis.opsForHash().get(key, "hash");
        if (name == null || hash == null) {
            return Optional.empty();
        }
        return Optional.of(new User(name.toString(), hash.toString()));
    }
}
