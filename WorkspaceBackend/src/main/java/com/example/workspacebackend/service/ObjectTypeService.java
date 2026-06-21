package com.example.workspacebackend.service;

import com.example.workspacebackend.dto.CreateObjectTypeDto;
import com.example.workspacebackend.dto.FieldDefinitionDto;
import com.example.workspacebackend.dto.ObjectTypeDto;
import com.example.workspacebackend.model.FieldDefinition;
import com.example.workspacebackend.model.ObjectType;
import com.example.workspacebackend.model.User;
import com.example.workspacebackend.model.enums.WorkspaceRole;
import com.example.workspacebackend.repository.FieldDefinitionRepository;
import com.example.workspacebackend.repository.ObjectTypeRepository;
import com.example.workspacebackend.repository.WorkspaceObjectRepository;
import com.example.workspacebackend.repository.WorkspaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ObjectTypeService {

    private final ObjectTypeRepository objectTypeRepo;
    private final FieldDefinitionRepository fieldDefRepo;
    private final WorkspaceObjectRepository objectRepo;
    private final WorkspaceRepository workspaceRepo;
    private final PermissionService permissionService;

    @Transactional
    public ObjectTypeDto create(Long workspaceId, CreateObjectTypeDto dto, User actor) {
        permissionService.requireAtLeast(actor, workspaceId, WorkspaceRole.ADMIN);
        var workspace = workspaceRepo.findById(workspaceId)
            .orElseThrow(() -> new RuntimeException("Workspace not found: " + workspaceId));

        ObjectType objectType = ObjectType.builder()
            .workspace(workspace)
            .name(dto.name())
            .icon(dto.icon())
            .createdBy(actor)
            .build();
        objectType = objectTypeRepo.save(objectType);

        if (dto.fields() != null) {
            saveFields(objectType, dto.fields());
        }
        return toDto(objectType);
    }

    public List<ObjectTypeDto> getByWorkspace(Long workspaceId, User actor) {
        permissionService.requireAtLeast(actor, workspaceId, WorkspaceRole.MEMBER);
        return objectTypeRepo.findByWorkspaceId(workspaceId)
            .stream().map(this::toDto).toList();
    }

    public ObjectTypeDto getById(Long workspaceId, Long typeId, User actor) {
        permissionService.requireAtLeast(actor, workspaceId, WorkspaceRole.MEMBER);
        ObjectType ot = objectTypeRepo.findByIdAndWorkspaceId(typeId, workspaceId)
            .orElseThrow(() -> new RuntimeException("ObjectType not found: " + typeId));
        return toDto(ot);
    }

    @Transactional
    public ObjectTypeDto update(Long workspaceId, Long typeId, CreateObjectTypeDto dto, User actor) {
        permissionService.requireAtLeast(actor, workspaceId, WorkspaceRole.ADMIN);
        ObjectType ot = objectTypeRepo.findByIdAndWorkspaceId(typeId, workspaceId)
            .orElseThrow(() -> new RuntimeException("ObjectType not found: " + typeId));

        ot.setName(dto.name());
        ot.setIcon(dto.icon());
        objectTypeRepo.save(ot);

        if (dto.fields() != null) {
            fieldDefRepo.deleteAllByObjectTypeId(typeId);
            saveFields(ot, dto.fields());
        }
        return toDto(ot);
    }

    @Transactional
    public void delete(Long workspaceId, Long typeId, User actor) {
        permissionService.requireOwner(actor, workspaceId);
        ObjectType ot = objectTypeRepo.findByIdAndWorkspaceId(typeId, workspaceId)
            .orElseThrow(() -> new RuntimeException("ObjectType not found: " + typeId));
        objectRepo.deleteAllByObjectTypeId(typeId);
        fieldDefRepo.deleteAllByObjectTypeId(typeId);
        objectTypeRepo.delete(ot);
    }

    private void saveFields(ObjectType objectType, List<FieldDefinitionDto> fields) {
        for (int i = 0; i < fields.size(); i++) {
            FieldDefinitionDto dto = fields.get(i);
            FieldDefinition fd = FieldDefinition.builder()
                .objectType(objectType)
                .name(dto.name())
                .label(dto.label())
                .fieldType(dto.fieldType())
                .required(dto.required())
                .position(dto.position() != 0 ? dto.position() : i)
                .options(dto.options())
                .build();
            fieldDefRepo.save(fd);
        }
    }

    private ObjectTypeDto toDto(ObjectType ot) {
        List<FieldDefinitionDto> fields = fieldDefRepo.findByObjectTypeIdOrderByPosition(ot.getId())
            .stream().map(FieldDefinitionDto::from).toList();
        return ObjectTypeDto.from(ot, fields);
    }
}
