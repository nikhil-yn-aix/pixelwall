package dev.pixelwall.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;

import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

class TokenServiceTest {

    static final String SECRET = "test-secret-test-secret-test-secret-123";

    NimbusJwtDecoder decoder(String secret) {
        return NimbusJwtDecoder.withSecretKey(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"))
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }

    @Test
    void tokenCarriesUsernameAndExpiry() {
        TokenResponse response = new TokenService(new AuthProperties(SECRET, 10)).issue("Nikhil");

        Jwt jwt = decoder(SECRET).decode(response.token());

        assertThat(jwt.getSubject()).isEqualTo("Nikhil");
        assertThat(jwt.getExpiresAt()).isBetween(Instant.now().plus(Duration.ofMinutes(9)), Instant.now().plus(Duration.ofMinutes(11)));
    }

    @Test
    void tokenIsRejectedWithAnotherSecret() {
        TokenResponse response = new TokenService(new AuthProperties(SECRET, 10)).issue("Nikhil");

        assertThatThrownBy(() -> decoder("another-secret-another-secret-12345").decode(response.token()))
                .isInstanceOf(JwtException.class);
    }
}
