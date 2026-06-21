package com.example.workspacebackend.service;

import com.example.workspacebackend.config.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String SECRET =
        "dGVzdC1zZWNyZXQta2V5LW11c3QtYmUtYXQtbGVhc3QtMjU2LWJpdHMtbG9uZw==";
    private static final long EXPIRATION_MS = 3_600_000L; // 1 hour

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET, EXPIRATION_MS);
    }

    @Test
    void generateToken_returnsNonNullToken() {
        String token = jwtService.generateToken("user@example.com");
        assertThat(token).isNotNull().isNotEmpty();
    }

    @Test
    void generateToken_producesThreeDotSeparatedJwt() {
        String token = jwtService.generateToken("user@example.com");
        assertThat(token.split("\\.")).hasSize(3);
    }

    @Test
    void extractEmail_fromGeneratedToken_returnsCorrectEmail() {
        String email = "alice@example.com";
        String token = jwtService.generateToken(email);
        assertThat(jwtService.extractEmail(token)).isEqualTo(email);
    }

    @Test
    void isTokenValid_withValidTokenAndMatchingEmail_returnsTrue() {
        String email = "bob@example.com";
        String token = jwtService.generateToken(email);
        assertThat(jwtService.isTokenValid(token, email)).isTrue();
    }

    @Test
    void isTokenValid_withValidTokenButDifferentEmail_returnsFalse() {
        String token = jwtService.generateToken("alice@example.com");
        assertThat(jwtService.isTokenValid(token, "mallory@example.com")).isFalse();
    }

    @Test
    void isTokenValid_withExpiredToken_returnsFalse() {
        JwtService shortLivedService = new JwtService(SECRET, 1L); // 1 ms expiration
        String token = shortLivedService.generateToken("user@example.com");
        // give it time to expire
        try { Thread.sleep(10); } catch (InterruptedException ignored) {}
        assertThat(shortLivedService.isTokenValid(token, "user@example.com")).isFalse();
    }

    @Test
    void isTokenValid_withGarbageToken_returnsFalse() {
        assertThat(jwtService.isTokenValid("this.is.garbage", "user@example.com")).isFalse();
    }
}
