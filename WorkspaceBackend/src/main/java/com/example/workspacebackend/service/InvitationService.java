package com.example.workspacebackend.service;

import com.example.workspacebackend.dto.InviteMemberDto;
import com.example.workspacebackend.model.User;
import com.example.workspacebackend.model.WorkspaceInvitation;
import com.example.workspacebackend.model.WorkspaceMember;
import com.example.workspacebackend.model.Workspace;
import com.example.workspacebackend.model.enums.InvitationStatus;
import com.example.workspacebackend.repository.UserRepository;
import com.example.workspacebackend.repository.WorkspaceInvitationRepository;
import com.example.workspacebackend.repository.WorkspaceMemberRepository;
import com.example.workspacebackend.repository.WorkspaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class InvitationService {

    private final WorkspaceInvitationRepository invitationRepo;
    private final WorkspaceMemberRepository memberRepo;
    private final WorkspaceRepository workspaceRepo;
    private final UserRepository userRepo;
    private final PermissionService permissionService;

    @Transactional
    public WorkspaceInvitation send(Long workspaceId, InviteMemberDto dto, User actor) {
        Workspace workspace = workspaceRepo.findById(workspaceId)
            .orElseThrow(() -> new RuntimeException("Workspace not found: " + workspaceId));

        permissionService.requireOwner(actor, workspaceId);

        User invitee = userRepo.findByEmail(dto.email())
            .orElseThrow(() -> new RuntimeException("User not found: " + dto.email()));

        if (memberRepo.existsByWorkspaceIdAndUserId(workspaceId, invitee.getId())) {
            throw new IllegalStateException("User is already a member of this workspace");
        }

        if (invitationRepo.existsByWorkspaceIdAndInviteeIdAndStatus(
                workspaceId, invitee.getId(), InvitationStatus.PENDING)) {
            throw new IllegalStateException("Invitation already sent to this user");
        }

        return invitationRepo.save(WorkspaceInvitation.builder()
            .workspace(workspace)
            .invitee(invitee)
            .inviter(actor)
            .role(dto.role())
            .build());
    }

    public List<WorkspaceInvitation> getPendingForUser(User user) {
        return invitationRepo.findByInviteeIdAndStatus(user.getId(), InvitationStatus.PENDING);
    }

    @Transactional
    public void accept(Long invitationId, User user) {
        WorkspaceInvitation inv = findAndValidate(invitationId, user);

        inv.setStatus(InvitationStatus.ACCEPTED);
        invitationRepo.save(inv);

        memberRepo.save(WorkspaceMember.builder()
            .workspace(inv.getWorkspace())
            .user(user)
            .role(inv.getRole())
            .build());
    }

    @Transactional
    public void decline(Long invitationId, User user) {
        WorkspaceInvitation inv = findAndValidate(invitationId, user);
        inv.setStatus(InvitationStatus.DECLINED);
        invitationRepo.save(inv);
    }

    private WorkspaceInvitation findAndValidate(Long id, User user) {
        WorkspaceInvitation inv = invitationRepo.findById(id)
            .orElseThrow(() -> new RuntimeException("Invitation not found"));

        if (!inv.getInvitee().getId().equals(user.getId())) {
            throw new AccessDeniedException("Not your invitation");
        }
        if (inv.getStatus() != InvitationStatus.PENDING) {
            throw new IllegalStateException("Invitation is no longer pending");
        }
        return inv;
    }
}
