package com.example.workspacebackend.dto;

import com.example.workspacebackend.model.WorkspaceInvitation;
import com.example.workspacebackend.model.enums.InvitationStatus;
import com.example.workspacebackend.model.enums.WorkspaceRole;

import java.time.LocalDateTime;

public record InvitationDto(
    Long id,
    Long workspaceId,
    String workspaceName,
    String inviterEmail,
    WorkspaceRole role,
    InvitationStatus status,
    LocalDateTime createdAt
) {
    public static InvitationDto from(WorkspaceInvitation inv) {
        return new InvitationDto(
            inv.getId(),
            inv.getWorkspace().getId(),
            inv.getWorkspace().getName(),
            inv.getInviter().getEmail(),
            inv.getRole(),
            inv.getStatus(),
            inv.getCreatedAt()
        );
    }
}
