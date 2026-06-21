package com.example.workspacebackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdatePasswordDto(
    @NotBlank String currentPassword,
    @NotBlank @Size(min = 8) String newPassword
) {}
