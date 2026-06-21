package com.example.workspacebackend.service;

import com.example.workspacebackend.dto.CreateWorkspaceDto;
import com.example.workspacebackend.dto.InviteMemberDto;
import com.example.workspacebackend.model.User;
import com.example.workspacebackend.model.Workspace;
import com.example.workspacebackend.model.WorkspaceMember;
import com.example.workspacebackend.model.enums.WorkspaceRole;
import com.example.workspacebackend.repository.UserRepository;
import com.example.workspacebackend.repository.WorkspaceInvitationRepository;
import com.example.workspacebackend.repository.WorkspaceMemberRepository;
import com.example.workspacebackend.repository.WorkspaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WorkspaceService {

    private final WorkspaceRepository workspaceRepo;
    private final WorkspaceMemberRepository memberRepo;
    private final WorkspaceInvitationRepository invitationRepo;
    private final UserRepository userRepo;
    private final PermissionService permissionService;

    @Transactional
    public Workspace createWorkspace(CreateWorkspaceDto dto, User creator) {
        Workspace workspace = Workspace.builder()
            .name(dto.name())
            .description(dto.description())
            .owner(creator)
            .build();
        workspace = workspaceRepo.save(workspace);

        WorkspaceMember ownerMembership = WorkspaceMember.builder()
            .workspace(workspace)
            .user(creator)
            .role(WorkspaceRole.OWNER)
            .build();
        memberRepo.save(ownerMembership);

        return workspace;
    }

    public List<Workspace> getAccessibleWorkspaces(User user) {
        return workspaceRepo.findAllAccessibleByUserId(user.getId());
    }

    @Transactional
    public void deleteWorkspace(Long workspaceId, User actor) {
        Workspace workspace = workspaceRepo.findById(workspaceId)
            .orElseThrow(() -> new RuntimeException("Workspace not found: " + workspaceId));
        permissionService.requireOwner(actor, workspaceId);
        invitationRepo.deleteAllByWorkspaceId(workspaceId);
        memberRepo.deleteAllByWorkspaceId(workspaceId);
        workspaceRepo.delete(workspace);
    }

    @Transactional
    public WorkspaceMember inviteMember(Long workspaceId, InviteMemberDto dto, User actor) {
        Workspace workspace = workspaceRepo.findById(workspaceId)
            .orElseThrow(() -> new RuntimeException("Workspace not found: " + workspaceId));

        permissionService.requireOwner(actor, workspaceId);

        User invitee = userRepo.findByEmail(dto.email())
            .orElseThrow(() -> new RuntimeException("User not found: " + dto.email()));

        if (memberRepo.existsByWorkspaceIdAndUserId(workspaceId, invitee.getId())) {
            throw new IllegalStateException("User is already a member of this workspace");
        }

        WorkspaceMember member = WorkspaceMember.builder()
            .workspace(workspace)
            .user(invitee)
            .role(dto.role())
            .build();
        return memberRepo.save(member);
    }

    @Transactional
    public void removeMember(Long workspaceId, Long userId, User actor) {
        workspaceRepo.findById(workspaceId)
            .orElseThrow(() -> new RuntimeException("Workspace not found: " + workspaceId));
        permissionService.requireOwner(actor, workspaceId);

        WorkspaceMember member = memberRepo.findByWorkspaceIdAndUserId(workspaceId, userId)
            .orElseThrow(() -> new RuntimeException("Member not found"));
        memberRepo.delete(member);
    }

    public List<WorkspaceMember> getMembers(Long workspaceId, User actor) {
        workspaceRepo.findById(workspaceId)
            .orElseThrow(() -> new RuntimeException("Workspace not found: " + workspaceId));
        permissionService.requireAtLeast(actor, workspaceId, WorkspaceRole.MEMBER);
        return memberRepo.findAllByWorkspaceId(workspaceId);
    }

    @Transactional
    public void updateMemberRole(Long workspaceId, Long userId, WorkspaceRole newRole, User actor) {
        workspaceRepo.findById(workspaceId)
            .orElseThrow(() -> new RuntimeException("Workspace not found: " + workspaceId));
        permissionService.requireOwner(actor, workspaceId);

        WorkspaceMember member = memberRepo.findByWorkspaceIdAndUserId(workspaceId, userId)
            .orElseThrow(() -> new RuntimeException("Member not found"));
        member.setRole(newRole);
        memberRepo.save(member);
    }
}
