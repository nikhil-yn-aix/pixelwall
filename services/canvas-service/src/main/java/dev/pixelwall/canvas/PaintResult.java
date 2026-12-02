package dev.pixelwall.canvas;

/**
 * @param scored   true when the paint event was accepted by the message broker
 * @param standing the painter's leaderboard place, or null when leaderboard-service did not answer
 */
public record PaintResult(int x, int y, String color, boolean scored, Standing standing) {
}
