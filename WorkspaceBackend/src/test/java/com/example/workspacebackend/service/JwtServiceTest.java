package com.example.workspacebackend.service;

import com.example.workspacebackend.config.JwtService;
import com.example.workspacebackend.model.User;
import com.example.workspacebackend.model.enums.GlobalRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String SECRET =
        "dGVzdC1zZWNyZXQta2V5LW11c3QtYmUtYXQtbGVhc3QtMjU2LWJpdHMtbG9uZw==";
    private static final long EXPIRATION_MS = 3_600_000L;

    private JwtService jwtService;

    private User user(String email) {
        return User.builder().id(1L).email(email).globalRole(GlobalRole.USER).build();
    }

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET, EXPIRATION_MS);
    }

    @Test
    void generateToken_returnsNonNullToken() {
        String token = jwtService.generateToken(user("user@example.com"));
        assertThat(token).isNotNull().isNotEmpty();
    }

    @Test
    void generateToken_producesThreeDotSeparatedJwt() {
        String token = jwtService.generateToken(user("user@example.com"));
        assertThat(token.split("\\.")).hasSize(3);
    }

    @Test
    void extractEmail_fromGeneratedToken_returnsCorrectEmail() {
        String email = "alice@example.com";
        String token = jwtService.generateToken(user(email));
        assertThat(jwtService.extractEmail(token)).isEqualTo(email);
    }

    @Test
    void isTokenValid_withValidTokenAndMatchingEmail_returnsTrue() {
        String email = "bob@example.com";
        String token = jwtService.generateToken(user(email));
        assertThat(jwtService.isTokenValid(token, email)).isTrue();
    }

    @Test
    void isTokenValid_withValidTokenButDifferentEmail_returnsFalse() {
        String token = jwtService.generateToken(user("alice@example.com"));
        assertThat(jwtService.isTokenValid(token, "mallory@example.com")).isFalse();
    }

    @Test
    void isTokenValid_withExpiredToken_returnsFalse() {
        JwtService shortLivedService = new JwtService(SECRET, 1L);
        String token = shortLivedService.generateToken(user("user@example.com"));
        try { Thread.sleep(10); } catch (InterruptedException ignored) {}
        assertThat(shortLivedService.isTokenValid(token, "user@example.com")).isFalse();
    }

    @Test
    void isTokenValid_withGarbageToken_returnsFalse() {
        assertThat(jwtService.isTokenValid("this.is.garbage", "user@example.com")).isFalse();
    }

    @Test
    void generateToken_includesRoleClaim() {
        User admin = User.builder().id(2L).email("admin@example.com").globalRole(GlobalRole.SUPER_ADMIN).build();
        String token = jwtService.generateToken(admin);
        // JWT payload is base64url encoded — verify role is embedded
        String payload = new String(java.util.Base64.getUrlDecoder().decode(token.split("\\.")[1]));
        assertThat(payload).contains("SUPER_ADMIN");
    }
}
