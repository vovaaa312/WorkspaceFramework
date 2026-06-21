package com.example.workspacebackend.controller;

import com.example.workspacebackend.dto.AuthResponseDto;
import com.example.workspacebackend.dto.LoginDto;
import com.example.workspacebackend.dto.RegisterDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.DefaultResponseErrorHandler;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class AuthControllerTest {

    @LocalServerPort
    private int port;

    private RestTemplate restTemplate;

    @BeforeEach
    void setUp() {
        restTemplate = new RestTemplate();
        restTemplate.setErrorHandler(new DefaultResponseErrorHandler() {
            @Override
            public boolean hasError(HttpStatusCode statusCode) { return false; }
        });
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void register_validCredentials_returns201WithToken() {
        ResponseEntity<AuthResponseDto> response = post(
            "/api/auth/register",
            new RegisterDto("newuser@example.com", "password123"),
            AuthResponseDto.class, null
        );
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().token()).isNotBlank();
    }

    @Test
    void register_duplicateEmail_returns409() {
        RegisterDto dto = new RegisterDto("duplicate@example.com", "password123");
        post("/api/auth/register", dto, AuthResponseDto.class, null);

        ResponseEntity<String> second = post("/api/auth/register", dto, String.class, null);
        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void register_invalidEmail_returns400() {
        ResponseEntity<String> response = post(
            "/api/auth/register",
            new RegisterDto("not-an-email", "password123"),
            String.class, null
        );
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void register_shortPassword_returns400() {
        ResponseEntity<String> response = post(
            "/api/auth/register",
            new RegisterDto("user@example.com", "123"),
            String.class, null
        );
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void login_validCredentials_returns200WithToken() {
        post("/api/auth/register", new RegisterDto("loginuser@example.com", "secret123"), AuthResponseDto.class, null);

        ResponseEntity<AuthResponseDto> response = post(
            "/api/auth/login",
            new LoginDto("loginuser@example.com", "secret123"),
            AuthResponseDto.class, null
        );
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().token()).isNotBlank();
    }

    @Test
    void login_wrongPassword_returns401() {
        post("/api/auth/register", new RegisterDto("wrongpass@example.com", "correctPass1"), AuthResponseDto.class, null);

        ResponseEntity<String> response = post(
            "/api/auth/login",
            new LoginDto("wrongpass@example.com", "wrongPassword"),
            String.class, null
        );
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void login_unknownEmail_returns401() {
        ResponseEntity<String> response = post(
            "/api/auth/login",
            new LoginDto("nobody@example.com", "anyPassword"),
            String.class, null
        );
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    <T> ResponseEntity<T> post(String path, Object body, Class<T> responseType, String bearerToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (bearerToken != null) headers.setBearerAuth(bearerToken);
        return restTemplate.exchange(url(path), HttpMethod.POST, new HttpEntity<>(body, headers), responseType);
    }
}
