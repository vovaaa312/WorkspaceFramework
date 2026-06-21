package com.example.workspacebackend.dto;

import com.example.workspacebackend.model.Workspace;

import java.time.LocalDateTime;

public record AdminWorkspaceDto(
    Long id,
    String name,
    String ownerEmail,
    int memberCount,
    LocalDateTime createdAt
) {
    public static AdminWorkspaceDto from(Workspace ws, int memberCount) {
        return new AdminWorkspaceDto(ws.getId(), ws.getName(), ws.getOwner().getEmail(), memberCount, ws.getCreatedAt());
    }
}
