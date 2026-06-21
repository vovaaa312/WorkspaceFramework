package com.example.workspacebackend.dto;

import com.example.workspacebackend.model.FieldDefinition;
import com.example.workspacebackend.model.enums.FieldType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

public record FieldDefinitionDto(
    Long id,
    @NotBlank String name,
    @NotBlank String label,
    @NotNull FieldType fieldType,
    boolean required,
    int position,
    Map<String, Object> options
) {
    public static FieldDefinitionDto from(FieldDefinition fd) {
        return new FieldDefinitionDto(
            fd.getId(), fd.getName(), fd.getLabel(), fd.getFieldType(),
            fd.isRequired(), fd.getPosition(), fd.getOptions()
        );
    }
}
