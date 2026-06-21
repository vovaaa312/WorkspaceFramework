package com.example.workspacebackend.dto;

import com.example.workspacebackend.model.enums.GlobalRole;
import jakarta.validation.constraints.NotNull;

public record UpdateUserRoleDto(@NotNull GlobalRole globalRole) {}
