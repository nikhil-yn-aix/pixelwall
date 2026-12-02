package dev.pixelwall.canvas;

import java.time.Instant;

/** The asynchronous event canvas-service publishes after every accepted pixel. */
public record PixelPainted(String user, int x, int y, String color, Instant paintedAt) {
}
