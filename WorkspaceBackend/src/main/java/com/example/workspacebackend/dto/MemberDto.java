package com.example.workspacebackend.dto;

import com.example.workspacebackend.model.WorkspaceMember;
import com.example.workspacebackend.model.enums.WorkspaceRole;

public record MemberDto(
    Long userId,
    String email,
    WorkspaceRole role
) {
    public static MemberDto from(WorkspaceMember m) {
        return new MemberDto(m.getUser().getId(), m.getUser().getEmail(), m.getRole());
    }
}
