package com.example.workspacebackend.repository;

import com.example.workspacebackend.model.WorkspaceInvitation;
import com.example.workspacebackend.model.enums.InvitationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkspaceInvitationRepository extends JpaRepository<WorkspaceInvitation, Long> {
    List<WorkspaceInvitation> findByInviteeIdAndStatus(Long inviteeId, InvitationStatus status);
    boolean existsByWorkspaceIdAndInviteeIdAndStatus(Long workspaceId, Long inviteeId, InvitationStatus status);
    void deleteAllByWorkspaceId(Long workspaceId);
}
