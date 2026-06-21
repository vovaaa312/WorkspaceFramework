package com.example.workspacebackend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record CreateObjectTypeDto(
    @NotBlank String name,
    String icon,
    @Valid List<FieldDefinitionDto> fields
) {}
