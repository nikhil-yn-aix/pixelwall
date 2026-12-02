package dev.pixelwall.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

class UserHeaderFilterTest {

    UserHeaderFilter filter = new UserHeaderFilter();

    ServerHttpRequest run(MockServerWebExchange exchange, JwtAuthenticationToken authentication) {
        AtomicReference<ServerHttpRequest> seen = new AtomicReference<>();
        GatewayFilterChain chain = (ServerWebExchange e) -> {
            seen.set(e.getRequest());
            return Mono.empty();
        };
        Mono<Void> result = filter.filter(exchange, chain);
        if (authentication != null) {
            result = result.contextWrite(ReactiveSecurityContextHolder.withAuthentication(authentication));
        }
        result.block();
        return seen.get();
    }

    @Test
    void addsVerifiedUserFromToken() {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256").subject("nikhil").issuedAt(Instant.now()).build();
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/api/pixel"));

        ServerHttpRequest forwarded = run(exchange, new JwtAuthenticationToken(jwt));

        assertThat(forwarded.getHeaders().get("X-User")).containsExactly("nikhil");
    }

    @Test
    void forgedHeaderIsReplacedByTheTokenUser() {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256").subject("nikhil").issuedAt(Instant.now()).build();
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/pixel").header("X-User", "admin"));

        ServerHttpRequest forwarded = run(exchange, new JwtAuthenticationToken(jwt));

        assertThat(forwarded.getHeaders().get("X-User")).containsExactly("nikhil");
    }

    @Test
    void forgedHeaderIsDroppedWhenThereIsNoToken() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/canvas").header("X-User", "admin"));

        ServerHttpRequest forwarded = run(exchange, null);

        assertThat(forwarded.getHeaders().containsHeader("X-User")).isFalse();
    }
}
