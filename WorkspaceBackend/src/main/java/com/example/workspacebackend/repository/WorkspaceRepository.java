package com.example.workspacebackend.repository;

import com.example.workspacebackend.model.Workspace;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface WorkspaceRepository extends JpaRepository<Workspace, Long> {

    @Query("""
        SELECT DISTINCT w FROM Workspace w
        LEFT JOIN WorkspaceMember m ON m.workspace = w AND m.user.id = :userId
        WHERE w.owner.id = :userId OR m.id IS NOT NULL
        """)
    List<Workspace> findAllAccessibleByUserId(@Param("userId") Long userId);
}
