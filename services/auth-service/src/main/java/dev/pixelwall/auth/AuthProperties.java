package dev.pixelwall.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "pixelwall.jwt")
public record AuthProperties(String secret, int ttlMinutes) {
}
