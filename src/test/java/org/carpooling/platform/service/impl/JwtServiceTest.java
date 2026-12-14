package org.carpooling.platform.service.impl;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private final JwtService jwtService = new JwtService();
    private final UserDetails userDetails = User
            .withUsername("jane.doe@example.com")
            .password("hashed-password")
            .roles("PASSENGER")
            .build();

    @Test
    void ShouldValidateAccessTokenAsAccessToken() {
        String accessToken = jwtService.generateAccessToken(userDetails);

        assertThat(jwtService.isTokenValid(accessToken, userDetails)).isTrue();
        assertThat(jwtService.isRefreshTokenValid(accessToken, userDetails)).isFalse();
    }

    @Test
    void ShouldValidateRefreshTokenAsRefreshToken() {
        String refreshToken = jwtService.generateRefreshToken(userDetails);

        assertThat(jwtService.isRefreshTokenValid(refreshToken, userDetails)).isTrue();
        assertThat(jwtService.isTokenValid(refreshToken, userDetails)).isFalse();
    }

    @Test
    void ShouldRejectTokenForAnotherUser() {
        UserDetails anotherUser = User
                .withUsername("other@example.com")
                .password("hashed-password")
                .roles("PASSENGER")
                .build();

        String accessToken = jwtService.generateAccessToken(userDetails);

        assertThat(jwtService.isTokenValid(accessToken, anotherUser)).isFalse();
    }

    @Test
    void ShouldRejectTamperedToken() {
        String accessToken = jwtService.generateAccessToken(userDetails);
        String tamperedToken = accessToken.substring(0, accessToken.length() - 1)
                + (accessToken.endsWith("a") ? "b" : "a");

        assertThat(jwtService.isTokenValid(tamperedToken, userDetails)).isFalse();
    }

    @Test
    void ShouldRejectMalformedToken() {
        assertThatThrownBy(() -> jwtService.extractUsername("not-a-jwt"))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void ShouldRejectExpiredToken() {
        Instant issuedAt = Instant.parse("2026-01-01T00:00:00Z");
        JwtService issuer = new JwtService(
                Clock.fixed(issuedAt, ZoneOffset.UTC)
        );
        JwtService validator = new JwtService(
                Clock.fixed(issuedAt.plusSeconds(3601), ZoneOffset.UTC)
        );

        String accessToken = issuer.generateAccessToken(userDetails);

        assertThat(validator.isTokenValid(accessToken, userDetails)).isFalse();
    }

    @Test
    void ShouldRejectRevokedToken() {
        String accessToken = jwtService.generateAccessToken(userDetails);

        jwtService.revoke(accessToken);

        assertThat(jwtService.isRevoked(accessToken)).isTrue();
        assertThat(jwtService.isTokenValid(accessToken, userDetails)).isFalse();
    }

    @Test
    void ShouldRejectTokenWithInvalidSignature() {
        String token = Jwts.builder()
                .subject(userDetails.getUsername())
                .claim("type", "access")
                .id("foreign-token")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(
                        "different-signing-key-that-is-long-enough".getBytes()
                ))
                .compact();

        assertThat(jwtService.isTokenValid(token, userDetails)).isFalse();
    }
}
