package dev.pixelwall.canvas;

/** A painter's place on the leaderboard, as answered by leaderboard-service. */
public record Standing(long rank, long pixels) {
}
