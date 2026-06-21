package com.example.workspacebackend.dto;

import com.example.workspacebackend.model.Workspace;
import com.example.workspacebackend.model.enums.WorkspaceRole;

import java.time.LocalDateTime;

public record WorkspaceDto(
    Long id,
    String name,
    String description,
    Long ownerId,
    WorkspaceRole myRole,
    LocalDateTime createdAt
) {
    public static WorkspaceDto from(Workspace w, WorkspaceRole role) {
        return new WorkspaceDto(
            w.getId(),
            w.getName(),
            w.getDescription(),
            w.getOwner().getId(),
            role,
            w.getCreatedAt()
        );
    }
}
