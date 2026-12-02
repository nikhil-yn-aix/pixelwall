package dev.pixelwall.auth;

public record TokenResponse(String token, String username, long expiresInSeconds) {
}
