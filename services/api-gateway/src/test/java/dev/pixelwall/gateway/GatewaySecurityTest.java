package dev.pixelwall.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import javax.crypto.spec.SecretKeySpec;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.reactive.server.WebTestClient;

@AutoConfigureWebTestClient
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "pixelwall.jwt.secret=" + GatewaySecurityTest.SECRET,
                "eureka.client.enabled=false",
                "spring.cloud.discovery.enabled=false"
        })
class GatewaySecurityTest {

    static final String SECRET = "test-secret-test-secret-test-secret-123";

    @Autowired
    WebTestClient client;

    static String token(String secret, Instant expiresAt) {
        SecretKeySpec key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        NimbusJwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("nikhil")
                .issuedAt(expiresAt.minusSeconds(3600))
                .expiresAt(expiresAt)
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    int paintStatus(String bearer) {
        WebTestClient.RequestBodySpec request = client.post().uri("/api/pixel");
        if (bearer != null) {
            request.headers(h -> h.setBearerAuth(bearer));
        }
        return request.exchange().returnResult(String.class).getStatus().value();
    }

    @Test
    void paintingWithoutTokenIsRejected() {
        assertThat(paintStatus(null)).isEqualTo(401);
    }

    @Test
    void paintingWithTokenSignedByAnotherSecretIsRejected() {
        assertThat(paintStatus(token("another-secret-another-secret-12345", Instant.now().plusSeconds(600)))).isEqualTo(401);
    }

    @Test
    void paintingWithExpiredTokenIsRejected() {
        assertThat(paintStatus(token(SECRET, Instant.now().minusSeconds(600)))).isEqualTo(401);
    }

    @Test
    void paintingWithGarbageTokenIsRejected() {
        assertThat(paintStatus("not-a-jwt")).isEqualTo(401);
    }

    @Test
    void paintingWithValidTokenPassesTheGateway() {
        // No canvas-service is registered in this test, so the gateway answers 503 after letting the request through.
        assertThat(paintStatus(token(SECRET, Instant.now().plusSeconds(600)))).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE.value());
    }

    @Test
    void readingTheWallNeedsNoToken() {
        int status = client.get().uri("/api/canvas").exchange().returnResult(String.class).getStatus().value();

        assertThat(status).isNotIn(401, 403);
    }

    @Test
    void loginAndRegisterNeedNoToken() {
        int status = client.post().uri("/auth/login").exchange().returnResult(String.class).getStatus().value();

        assertThat(status).isNotIn(401, 403);
    }

    @Test
    void internalEndpointsAreNeverReachable() {
        int anonymous = client.get().uri("/internal/rank/nikhil").exchange().returnResult(String.class).getStatus().value();
        int authenticated = client.get().uri("/internal/rank/nikhil")
                .headers(h -> h.setBearerAuth(token(SECRET, Instant.now().plusSeconds(600))))
                .exchange().returnResult(String.class).getStatus().value();

        assertThat(anonymous).isEqualTo(401);
        assertThat(authenticated).isEqualTo(403);
    }

    @Test
    void unknownPathsAreNotFound() {
        int status = client.get().uri("/secret-admin").exchange().returnResult(String.class).getStatus().value();

        assertThat(status).isEqualTo(404);
    }
}
