package com.example.workspacebackend.repository;

import com.example.workspacebackend.model.ObjectType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ObjectTypeRepository extends JpaRepository<ObjectType, Long> {
    List<ObjectType> findByWorkspaceId(Long workspaceId);
    Optional<ObjectType> findByIdAndWorkspaceId(Long id, Long workspaceId);
    void deleteAllByWorkspaceId(Long workspaceId);
}
