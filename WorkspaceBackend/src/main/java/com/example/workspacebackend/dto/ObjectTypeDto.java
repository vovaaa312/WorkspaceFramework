package com.example.workspacebackend.dto;

import com.example.workspacebackend.model.ObjectType;

import java.time.LocalDateTime;
import java.util.List;

public record ObjectTypeDto(
    Long id,
    Long workspaceId,
    String name,
    String icon,
    LocalDateTime createdAt,
    List<FieldDefinitionDto> fields
) {
    public static ObjectTypeDto from(ObjectType ot, List<FieldDefinitionDto> fields) {
        return new ObjectTypeDto(
            ot.getId(), ot.getWorkspace().getId(), ot.getName(), ot.getIcon(),
            ot.getCreatedAt(), fields
        );
    }
}
