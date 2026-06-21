package com.example.workspacebackend.dto;

import com.example.workspacebackend.model.WorkspaceObject;

import java.time.LocalDateTime;
import java.util.Map;

public record ObjectDto(
    Long id,
    Long objectTypeId,
    Long workspaceId,
    Map<String, Object> data,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public static ObjectDto from(WorkspaceObject obj) {
        return new ObjectDto(
            obj.getId(),
            obj.getObjectType().getId(),
            obj.getWorkspace().getId(),
            obj.getData(),
            obj.getCreatedAt(),
            obj.getUpdatedAt()
        );
    }
}
