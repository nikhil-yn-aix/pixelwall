package dev.pixelwall.leaderboard;

import java.time.Instant;

/** The event canvas-service publishes after every accepted pixel. Only the painter is used here. */
public record PixelPainted(String user, int x, int y, String color, Instant paintedAt) {
}
