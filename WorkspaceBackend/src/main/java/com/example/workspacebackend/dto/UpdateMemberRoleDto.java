package com.example.workspacebackend.dto;

import com.example.workspacebackend.model.enums.WorkspaceRole;
import jakarta.validation.constraints.NotNull;

public record UpdateMemberRoleDto(@NotNull WorkspaceRole role) {}
