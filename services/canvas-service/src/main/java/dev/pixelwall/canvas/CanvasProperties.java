package dev.pixelwall.canvas;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "pixelwall")
public record CanvasProperties(int gridSize, int cooldownSeconds, String leaderboardUrl) {
}
