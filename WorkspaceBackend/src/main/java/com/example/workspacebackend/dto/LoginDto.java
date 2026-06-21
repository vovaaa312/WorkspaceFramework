package com.example.workspacebackend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginDto(
    @Email @NotBlank String email,
    @NotBlank String password
) {}
