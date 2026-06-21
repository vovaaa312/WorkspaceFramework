package com.example.workspacebackend.repository;

import com.example.workspacebackend.model.FieldDefinition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FieldDefinitionRepository extends JpaRepository<FieldDefinition, Long> {
    List<FieldDefinition> findByObjectTypeIdOrderByPosition(Long objectTypeId);
    void deleteAllByObjectTypeId(Long objectTypeId);
}
