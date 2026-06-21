package com.example.workspacebackend.service;

import com.example.workspacebackend.dto.CreateWorkspaceDto;
import com.example.workspacebackend.dto.InviteMemberDto;
import com.example.workspacebackend.model.User;
import com.example.workspacebackend.model.Workspace;
import com.example.workspacebackend.model.WorkspaceMember;
import com.example.workspacebackend.model.enums.GlobalRole;
import com.example.workspacebackend.model.enums.WorkspaceRole;
import com.example.workspacebackend.repository.UserRepository;
import com.example.workspacebackend.repository.WorkspaceInvitationRepository;
import com.example.workspacebackend.repository.WorkspaceMemberRepository;
import com.example.workspacebackend.repository.WorkspaceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkspaceServiceTest {

    @Mock private WorkspaceRepository workspaceRepo;
    @Mock private WorkspaceMemberRepository memberRepo;
    @Mock private WorkspaceInvitationRepository invitationRepo;
    @Mock private UserRepository userRepo;
    @Mock private PermissionService permissionService;

    private WorkspaceService workspaceService;

    private User owner;
    private User otherUser;
    private Workspace workspace;

    @BeforeEach
    void setUp() {
        workspaceService = new WorkspaceService(workspaceRepo, memberRepo, invitationRepo, userRepo, permissionService);

        owner = User.builder().id(1L).email("owner@test.com").globalRole(GlobalRole.USER).build();
        otherUser = User.builder().id(2L).email("other@test.com").globalRole(GlobalRole.USER).build();
        workspace = Workspace.builder().id(10L).name("My WS").owner(owner).build();
    }

    // --- createWorkspace ---

    @Test
    void createWorkspace_validData_savesWorkspaceAndCreatesOwnerMembership() {
        when(workspaceRepo.save(any())).thenReturn(workspace);

        Workspace result = workspaceService.createWorkspace(new CreateWorkspaceDto("My WS", null), owner);

        assertThat(result).isNotNull();
        verify(workspaceRepo).save(any(Workspace.class));
        verify(memberRepo).save(argThat(m ->
            m.getRole() == WorkspaceRole.OWNER && m.getUser().equals(owner)
        ));
    }

    // --- getAccessibleWorkspaces ---

    @Test
    void getAccessibleWorkspaces_returnsWorkspacesFromRepo() {
        when(workspaceRepo.findAllAccessibleByUserId(owner.getId())).thenReturn(List.of(workspace));

        List<Workspace> result = workspaceService.getAccessibleWorkspaces(owner);

        assertThat(result).hasSize(1).containsExactly(workspace);
    }

    // --- deleteWorkspace ---

    @Test
    void deleteWorkspace_asOwner_deletesWorkspace() {
        when(workspaceRepo.findById(workspace.getId())).thenReturn(Optional.of(workspace));
        doNothing().when(permissionService).requireOwner(owner, workspace.getId());

        workspaceService.deleteWorkspace(workspace.getId(), owner);

        verify(workspaceRepo).delete(workspace);
    }

    @Test
    void deleteWorkspace_workspaceNotFound_throwsException() {
        when(workspaceRepo.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workspaceService.deleteWorkspace(99L, owner))
            .isInstanceOf(RuntimeException.class);
    }

    @Test
    void deleteWorkspace_insufficientRole_throwsAccessDenied() {
        when(workspaceRepo.findById(workspace.getId())).thenReturn(Optional.of(workspace));
        doThrow(new AccessDeniedException("Insufficient workspace role"))
            .when(permissionService).requireOwner(otherUser, workspace.getId());

        assertThatThrownBy(() -> workspaceService.deleteWorkspace(workspace.getId(), otherUser))
            .isInstanceOf(AccessDeniedException.class);
    }

    // --- inviteMember ---

    @Test
    void inviteMember_asOwner_createsMembership() {
        when(workspaceRepo.findById(workspace.getId())).thenReturn(Optional.of(workspace));
        when(userRepo.findByEmail(otherUser.getEmail())).thenReturn(Optional.of(otherUser));
        when(memberRepo.existsByWorkspaceIdAndUserId(workspace.getId(), otherUser.getId())).thenReturn(false);
        doNothing().when(permissionService).requireOwner(owner, workspace.getId());

        workspaceService.inviteMember(workspace.getId(), new InviteMemberDto(otherUser.getEmail(), WorkspaceRole.MEMBER), owner);

        verify(memberRepo).save(argThat(m ->
            m.getRole() == WorkspaceRole.MEMBER
            && m.getUser().equals(otherUser)
            && m.getWorkspace().equals(workspace)
        ));
    }

    @Test
    void inviteMember_userAlreadyMember_throwsIllegalState() {
        when(workspaceRepo.findById(workspace.getId())).thenReturn(Optional.of(workspace));
        when(userRepo.findByEmail(otherUser.getEmail())).thenReturn(Optional.of(otherUser));
        when(memberRepo.existsByWorkspaceIdAndUserId(workspace.getId(), otherUser.getId())).thenReturn(true);
        doNothing().when(permissionService).requireOwner(owner, workspace.getId());

        assertThatThrownBy(() -> workspaceService.inviteMember(
                workspace.getId(), new InviteMemberDto(otherUser.getEmail(), WorkspaceRole.MEMBER), owner))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("already a member");
    }

    @Test
    void inviteMember_asAdmin_throwsAccessDenied() {
        when(workspaceRepo.findById(workspace.getId())).thenReturn(Optional.of(workspace));
        doThrow(new AccessDeniedException("Insufficient workspace role"))
            .when(permissionService).requireOwner(otherUser, workspace.getId());

        // permissions are checked BEFORE resolving the invitee, so email in DTO doesn't matter
        assertThatThrownBy(() -> workspaceService.inviteMember(
                workspace.getId(), new InviteMemberDto("anyone@test.com", WorkspaceRole.MEMBER), otherUser))
            .isInstanceOf(AccessDeniedException.class);
    }

    // --- removeMember ---

    @Test
    void removeMember_asOwner_deletesMembership() {
        WorkspaceMember member = WorkspaceMember.builder()
            .id(5L).workspace(workspace).user(otherUser).role(WorkspaceRole.MEMBER).build();
        when(workspaceRepo.findById(workspace.getId())).thenReturn(Optional.of(workspace));
        when(memberRepo.findByWorkspaceIdAndUserId(workspace.getId(), otherUser.getId()))
            .thenReturn(Optional.of(member));
        doNothing().when(permissionService).requireOwner(owner, workspace.getId());

        workspaceService.removeMember(workspace.getId(), otherUser.getId(), owner);

        verify(memberRepo).delete(member);
    }
}
