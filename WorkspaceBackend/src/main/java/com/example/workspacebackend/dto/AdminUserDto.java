package com.example.workspacebackend.dto;

import com.example.workspacebackend.model.User;
import com.example.workspacebackend.model.enums.GlobalRole;

import java.time.LocalDateTime;

public record AdminUserDto(
    Long id,
    String email,
    GlobalRole globalRole,
    boolean enabled,
    LocalDateTime createdAt
) {
    public static AdminUserDto from(User user) {
        return new AdminUserDto(user.getId(), user.getEmail(), user.getGlobalRole(), user.isEnabled(), user.getCreatedAt());
    }
}
