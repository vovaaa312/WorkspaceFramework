package com.example.workspacebackend.dto;

import com.example.workspacebackend.model.User;
import com.example.workspacebackend.model.enums.GlobalRole;

import java.time.LocalDateTime;

public record ProfileDto(
    Long id,
    String email,
    GlobalRole globalRole,
    LocalDateTime createdAt
) {
    public static ProfileDto from(User user) {
        return new ProfileDto(user.getId(), user.getEmail(), user.getGlobalRole(), user.getCreatedAt());
    }
}
