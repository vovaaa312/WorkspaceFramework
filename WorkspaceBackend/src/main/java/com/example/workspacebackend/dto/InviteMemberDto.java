package com.example.workspacebackend.dto;

import com.example.workspacebackend.model.enums.WorkspaceRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record InviteMemberDto(
    @Email @NotBlank String email,
    @NotNull WorkspaceRole role
) {}
