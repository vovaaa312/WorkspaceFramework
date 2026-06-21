package com.example.workspacebackend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record UpdateEmailDto(
    @NotBlank @Email String newEmail,
    @NotBlank String password
) {}
