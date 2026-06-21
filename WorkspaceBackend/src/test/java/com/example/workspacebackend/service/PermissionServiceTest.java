package com.example.workspacebackend.service;

import com.example.workspacebackend.model.User;
import com.example.workspacebackend.model.Workspace;
import com.example.workspacebackend.model.WorkspaceMember;
import com.example.workspacebackend.model.enums.GlobalRole;
import com.example.workspacebackend.model.enums.WorkspaceRole;
import com.example.workspacebackend.repository.WorkspaceMemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PermissionServiceTest {

    @Mock
    private WorkspaceMemberRepository memberRepo;

    private PermissionService permissionService;

    private User regularUser;
    private User superAdmin;
    private Workspace workspace;

    @BeforeEach
    void setUp() {
        permissionService = new PermissionService(memberRepo);

        regularUser = User.builder().id(1L).email("user@test.com").globalRole(GlobalRole.USER).build();
        superAdmin  = User.builder().id(2L).email("admin@test.com").globalRole(GlobalRole.SUPER_ADMIN).build();
        workspace   = Workspace.builder().id(10L).name("Test WS").owner(regularUser).build();
    }

    // --- getRole ---

    @Test
    void getRole_superAdmin_alwaysReturnsOwner() {
        WorkspaceRole role = permissionService.getRole(superAdmin, workspace.getId());
        assertThat(role).isEqualTo(WorkspaceRole.OWNER);
    }

    @Test
    void getRole_workspaceMember_returnsCorrectRole() {
        WorkspaceMember member = WorkspaceMember.builder()
            .workspace(workspace).user(regularUser).role(WorkspaceRole.ADMIN).build();
        when(memberRepo.findByWorkspaceIdAndUserId(workspace.getId(), regularUser.getId()))
            .thenReturn(Optional.of(member));

        assertThat(permissionService.getRole(regularUser, workspace.getId())).isEqualTo(WorkspaceRole.ADMIN);
    }

    @Test
    void getRole_nonMember_returnsNull() {
        when(memberRepo.findByWorkspaceIdAndUserId(workspace.getId(), regularUser.getId()))
            .thenReturn(Optional.empty());

        assertThat(permissionService.getRole(regularUser, workspace.getId())).isNull();
    }

    // --- requireAtLeast ---

    @Test
    void requireAtLeast_memberWithAdminRequirement_throwsAccessDenied() {
        WorkspaceMember member = WorkspaceMember.builder()
            .workspace(workspace).user(regularUser).role(WorkspaceRole.MEMBER).build();
        when(memberRepo.findByWorkspaceIdAndUserId(workspace.getId(), regularUser.getId()))
            .thenReturn(Optional.of(member));

        assertThatThrownBy(() -> permissionService.requireAtLeast(regularUser, workspace.getId(), WorkspaceRole.ADMIN))
            .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void requireAtLeast_adminWithAdminRequirement_doesNotThrow() {
        WorkspaceMember member = WorkspaceMember.builder()
            .workspace(workspace).user(regularUser).role(WorkspaceRole.ADMIN).build();
        when(memberRepo.findByWorkspaceIdAndUserId(workspace.getId(), regularUser.getId()))
            .thenReturn(Optional.of(member));

        // should not throw
        permissionService.requireAtLeast(regularUser, workspace.getId(), WorkspaceRole.ADMIN);
    }

    @Test
    void requireAtLeast_nonMember_throwsAccessDenied() {
        when(memberRepo.findByWorkspaceIdAndUserId(workspace.getId(), regularUser.getId()))
            .thenReturn(Optional.empty());

        assertThatThrownBy(() -> permissionService.requireAtLeast(regularUser, workspace.getId(), WorkspaceRole.MEMBER))
            .isInstanceOf(AccessDeniedException.class);
    }

    // --- requireOwner ---

    @Test
    void requireOwner_adminUser_throwsAccessDenied() {
        WorkspaceMember member = WorkspaceMember.builder()
            .workspace(workspace).user(regularUser).role(WorkspaceRole.ADMIN).build();
        when(memberRepo.findByWorkspaceIdAndUserId(workspace.getId(), regularUser.getId()))
            .thenReturn(Optional.of(member));

        assertThatThrownBy(() -> permissionService.requireOwner(regularUser, workspace.getId()))
            .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void requireOwner_ownerUser_doesNotThrow() {
        WorkspaceMember member = WorkspaceMember.builder()
            .workspace(workspace).user(regularUser).role(WorkspaceRole.OWNER).build();
        when(memberRepo.findByWorkspaceIdAndUserId(workspace.getId(), regularUser.getId()))
            .thenReturn(Optional.of(member));

        // should not throw
        permissionService.requireOwner(regularUser, workspace.getId());
    }

    @Test
    void requireOwner_superAdmin_doesNotThrow() {
        // SUPER_ADMIN bypasses all checks via getRole -> OWNER
        permissionService.requireOwner(superAdmin, workspace.getId());
    }
}
