package dev.pixelwall.canvas;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CanvasRepository {

    private static final String CANVAS_KEY = "pixelwall:canvas";
    private static final String COOLDOWN_PREFIX = "pixelwall:cooldown:";

    private final StringRedisTemplate redis;

    public CanvasRepository(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public void paint(int x, int y, String color) {
        redis.opsForHash().put(CANVAS_KEY, x + ":" + y, color);
    }

    public Map<String, String> pixels() {
        Map<String, String> pixels = new HashMap<>();
        redis.opsForHash().entries(CANVAS_KEY).forEach((cell, color) -> pixels.put(cell.toString(), color.toString()));
        return pixels;
    }

    public boolean startCooldown(String user, int seconds) {
        Boolean started = redis.opsForValue().setIfAbsent(COOLDOWN_PREFIX + user, "1", Duration.ofSeconds(seconds));
        return Boolean.TRUE.equals(started);
    }

    public long cooldownRemaining(String user) {
        Long seconds = redis.getExpire(COOLDOWN_PREFIX + user, TimeUnit.SECONDS);
        return seconds == null || seconds < 0 ? 0 : seconds;
    }
}
