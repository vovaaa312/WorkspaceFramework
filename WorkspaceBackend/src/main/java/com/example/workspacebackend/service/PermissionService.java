package com.example.workspacebackend.service;

import com.example.workspacebackend.model.User;
import com.example.workspacebackend.model.enums.GlobalRole;
import com.example.workspacebackend.model.enums.WorkspaceRole;
import com.example.workspacebackend.repository.WorkspaceMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PermissionService {

    private final WorkspaceMemberRepository memberRepo;

    public WorkspaceRole getRole(User user, Long workspaceId) {
        if (user.getGlobalRole() == GlobalRole.SUPER_ADMIN) {
            return WorkspaceRole.OWNER;
        }
        return memberRepo.findByWorkspaceIdAndUserId(workspaceId, user.getId())
            .map(m -> m.getRole())
            .orElse(null);
    }

    public void requireAtLeast(User user, Long workspaceId, WorkspaceRole minimum) {
        WorkspaceRole role = getRole(user, workspaceId);
        if (role == null || role.ordinal() < minimum.ordinal()) {
            throw new AccessDeniedException("Insufficient workspace role");
        }
    }

    public void requireOwner(User user, Long workspaceId) {
        requireAtLeast(user, workspaceId, WorkspaceRole.OWNER);
    }
}
