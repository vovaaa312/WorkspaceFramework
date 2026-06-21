package com.example.workspacebackend.repository;

import com.example.workspacebackend.model.WorkspaceObject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WorkspaceObjectRepository extends JpaRepository<WorkspaceObject, Long> {
    List<WorkspaceObject> findByObjectTypeIdAndWorkspaceId(Long objectTypeId, Long workspaceId);
    Optional<WorkspaceObject> findByIdAndWorkspaceId(Long id, Long workspaceId);
    void deleteAllByObjectTypeId(Long objectTypeId);
}
