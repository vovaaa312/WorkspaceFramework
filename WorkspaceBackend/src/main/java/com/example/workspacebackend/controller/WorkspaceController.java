package com.example.workspacebackend.controller;

import com.example.workspacebackend.dto.*;
import com.example.workspacebackend.model.User;
import com.example.workspacebackend.model.Workspace;
import com.example.workspacebackend.model.WorkspaceMember;
import com.example.workspacebackend.model.enums.WorkspaceRole;
import com.example.workspacebackend.service.InvitationService;
import com.example.workspacebackend.service.PermissionService;
import com.example.workspacebackend.service.UserService;
import com.example.workspacebackend.service.WorkspaceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/workspaces")
@RequiredArgsConstructor
public class WorkspaceController {

    private final WorkspaceService workspaceService;
    private final InvitationService invitationService;
    private final PermissionService permissionService;
    private final UserService userService;

    @GetMapping
    public List<WorkspaceDto> getWorkspaces(@AuthenticationPrincipal UserDetails principal) {
        User user = userService.findByEmail(principal.getUsername());
        List<Workspace> workspaces = workspaceService.getAccessibleWorkspaces(user);
        return workspaces.stream()
            .map(w -> WorkspaceDto.from(w, permissionService.getRole(user, w.getId())))
            .toList();
    }

    @PostMapping
    public ResponseEntity<WorkspaceDto> createWorkspace(
        @Valid @RequestBody CreateWorkspaceDto dto,
        @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userService.findByEmail(principal.getUsername());
        Workspace workspace = workspaceService.createWorkspace(dto, user);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(WorkspaceDto.from(workspace, WorkspaceRole.OWNER));
    }

    @PutMapping("/{id}")
    public WorkspaceDto updateWorkspace(
        @PathVariable Long id,
        @Valid @RequestBody CreateWorkspaceDto dto,
        @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userService.findByEmail(principal.getUsername());
        permissionService.requireAtLeast(user, id, WorkspaceRole.ADMIN);
        Workspace workspace = workspaceService.getAccessibleWorkspaces(user).stream()
            .filter(w -> w.getId().equals(id))
            .findFirst()
            .orElseThrow(() -> new RuntimeException("Workspace not found: " + id));
        workspace.setName(dto.name());
        workspace.setDescription(dto.description());
        return WorkspaceDto.from(workspace, permissionService.getRole(user, id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteWorkspace(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userService.findByEmail(principal.getUsername());
        workspaceService.deleteWorkspace(id, user);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/members")
    public List<MemberDto> getMembers(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userService.findByEmail(principal.getUsername());
        return workspaceService.getMembers(id, user).stream()
            .map(MemberDto::from)
            .toList();
    }

    @PostMapping("/{id}/invitations")
    public ResponseEntity<InvitationDto> sendInvitation(
        @PathVariable Long id,
        @Valid @RequestBody InviteMemberDto dto,
        @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userService.findByEmail(principal.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(InvitationDto.from(invitationService.send(id, dto, user)));
    }

    @PostMapping("/{id}/members")
    public ResponseEntity<MemberDto> inviteMember(
        @PathVariable Long id,
        @Valid @RequestBody InviteMemberDto dto,
        @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userService.findByEmail(principal.getUsername());
        WorkspaceMember member = workspaceService.inviteMember(id, dto, user);
        return ResponseEntity.status(HttpStatus.CREATED).body(MemberDto.from(member));
    }

    @PutMapping("/{id}/members/{userId}")
    public MemberDto updateMemberRole(
        @PathVariable Long id,
        @PathVariable Long userId,
        @Valid @RequestBody UpdateMemberRoleDto dto,
        @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userService.findByEmail(principal.getUsername());
        workspaceService.updateMemberRole(id, userId, dto.role(), user);
        WorkspaceMember updated = workspaceService.getMembers(id, user).stream()
            .filter(m -> m.getUser().getId().equals(userId))
            .findFirst()
            .orElseThrow();
        return MemberDto.from(updated);
    }

    @DeleteMapping("/{id}/members/{userId}")
    public ResponseEntity<Void> removeMember(
        @PathVariable Long id,
        @PathVariable Long userId,
        @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userService.findByEmail(principal.getUsername());
        workspaceService.removeMember(id, userId, user);
        return ResponseEntity.noContent().build();
    }
}
