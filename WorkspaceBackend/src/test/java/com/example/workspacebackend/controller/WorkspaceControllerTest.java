package com.example.workspacebackend.controller;

import com.example.workspacebackend.dto.*;
import com.example.workspacebackend.model.enums.WorkspaceRole;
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
class WorkspaceControllerTest {

    @LocalServerPort
    private int port;

    private RestTemplate http;
    private String ownerToken;
    private String memberToken;

    @BeforeEach
    void setUp() {
        http = new RestTemplate();
        http.setErrorHandler(new DefaultResponseErrorHandler() {
            @Override
            public boolean hasError(HttpStatusCode statusCode) { return false; }
        });
        ownerToken  = registerAndGetToken("owner-"  + System.nanoTime() + "@example.com", "password123");
        memberToken = registerAndGetToken("member-" + System.nanoTime() + "@example.com", "password123");
    }

    @Test
    void getWorkspaces_authenticated_returns200() {
        ResponseEntity<String> r = call("/api/workspaces", HttpMethod.GET, null, String.class, ownerToken);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void getWorkspaces_unauthenticated_returns401() {
        ResponseEntity<String> r = call("/api/workspaces", HttpMethod.GET, null, String.class, null);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void createWorkspace_authenticated_returns201WithOwnerRole() {
        ResponseEntity<WorkspaceDto> r = call(
            "/api/workspaces", HttpMethod.POST,
            new CreateWorkspaceDto("My WS", null),
            WorkspaceDto.class, ownerToken
        );
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(r.getBody()).isNotNull();
        assertThat(r.getBody().name()).isEqualTo("My WS");
        assertThat(r.getBody().myRole()).isEqualTo(WorkspaceRole.OWNER);
    }

    @Test
    void createWorkspace_unauthenticated_returns401() {
        ResponseEntity<String> r = call(
            "/api/workspaces", HttpMethod.POST,
            new CreateWorkspaceDto("WS", null),
            String.class, null
        );
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void deleteWorkspace_asOwner_returns204() {
        Long wsId = createWorkspace(ownerToken, "ToDelete");
        ResponseEntity<Void> r = call("/api/workspaces/" + wsId, HttpMethod.DELETE, null, Void.class, ownerToken);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    void deleteWorkspace_asMember_returns403() {
        Long wsId = createWorkspace(ownerToken, "Protected");
        String memberEmail = "member-" + System.nanoTime() + "@example.com";
        registerAndGetToken(memberEmail, "password123");
        inviteMember(ownerToken, wsId, memberEmail, WorkspaceRole.MEMBER);

        ResponseEntity<String> r = call("/api/workspaces/" + wsId, HttpMethod.DELETE, null, String.class, memberToken);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void inviteMember_asOwner_returns201() {
        Long wsId = createWorkspace(ownerToken, "Shared");
        String email = "guest-" + System.nanoTime() + "@example.com";
        registerAndGetToken(email, "password123");

        ResponseEntity<MemberDto> r = call(
            "/api/workspaces/" + wsId + "/members", HttpMethod.POST,
            new InviteMemberDto(email, WorkspaceRole.MEMBER),
            MemberDto.class, ownerToken
        );
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(r.getBody()).isNotNull();
        assertThat(r.getBody().email()).isEqualTo(email);
    }

    @Test
    void inviteMember_asMember_returns403() {
        Long wsId = createWorkspace(ownerToken, "Shared2");
        String guestEmail = "guest2-" + System.nanoTime() + "@example.com";
        registerAndGetToken(guestEmail, "password123");

        ResponseEntity<String> r = call(
            "/api/workspaces/" + wsId + "/members", HttpMethod.POST,
            new InviteMemberDto(guestEmail, WorkspaceRole.MEMBER),
            String.class, memberToken
        );
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    // --- helpers ---

    private String registerAndGetToken(String email, String password) {
        ResponseEntity<AuthResponseDto> r = call(
            "/api/auth/register", HttpMethod.POST,
            new RegisterDto(email, password),
            AuthResponseDto.class, null
        );
        return r.getBody().token();
    }

    private Long createWorkspace(String token, String name) {
        ResponseEntity<WorkspaceDto> r = call(
            "/api/workspaces", HttpMethod.POST,
            new CreateWorkspaceDto(name, null),
            WorkspaceDto.class, token
        );
        return r.getBody().id();
    }

    private void inviteMember(String ownerTok, Long wsId, String email, WorkspaceRole role) {
        call("/api/workspaces/" + wsId + "/members", HttpMethod.POST,
            new InviteMemberDto(email, role), String.class, ownerTok);
    }

    private <T> ResponseEntity<T> call(String path, HttpMethod method,
                                        Object body, Class<T> responseType, String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) headers.setBearerAuth(token);
        return http.exchange(
            "http://localhost:" + port + path,
            method, new HttpEntity<>(body, headers), responseType
        );
    }
}
