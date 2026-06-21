package com.example.workspacebackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateWorkspaceDto(
    @NotBlank @Size(max = 255) String name,
    String description
) {}
