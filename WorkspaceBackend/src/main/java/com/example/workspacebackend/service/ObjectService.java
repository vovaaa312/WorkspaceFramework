package com.example.workspacebackend.service;

import com.example.workspacebackend.dto.CreateObjectDto;
import com.example.workspacebackend.dto.ObjectDto;
import com.example.workspacebackend.model.FieldDefinition;
import com.example.workspacebackend.model.User;
import com.example.workspacebackend.model.WorkspaceObject;
import com.example.workspacebackend.model.enums.WorkspaceRole;
import com.example.workspacebackend.repository.FieldDefinitionRepository;
import com.example.workspacebackend.repository.ObjectTypeRepository;
import com.example.workspacebackend.repository.WorkspaceObjectRepository;
import com.example.workspacebackend.repository.WorkspaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ObjectService {

    private final WorkspaceObjectRepository objectRepo;
    private final ObjectTypeRepository objectTypeRepo;
    private final FieldDefinitionRepository fieldDefRepo;
    private final WorkspaceRepository workspaceRepo;
    private final PermissionService permissionService;

    @Transactional
    public ObjectDto create(Long workspaceId, Long typeId, CreateObjectDto dto, User actor) {
        permissionService.requireAtLeast(actor, workspaceId, WorkspaceRole.ADMIN);
        var objectType = objectTypeRepo.findByIdAndWorkspaceId(typeId, workspaceId)
            .orElseThrow(() -> new RuntimeException("ObjectType not found: " + typeId));
        var workspace = workspaceRepo.findById(workspaceId)
            .orElseThrow(() -> new RuntimeException("Workspace not found: " + workspaceId));

        List<FieldDefinition> fields = fieldDefRepo.findByObjectTypeIdOrderByPosition(typeId);
        validateData(dto.data(), fields);

        WorkspaceObject obj = WorkspaceObject.builder()
            .objectType(objectType)
            .workspace(workspace)
            .createdBy(actor)
            .data(dto.data() != null ? dto.data() : new java.util.HashMap<>())
            .build();
        return ObjectDto.from(objectRepo.save(obj));
    }

    public List<ObjectDto> getByType(Long workspaceId, Long typeId, User actor,
                                     String search, String sortField, String sortOrder) {
        permissionService.requireAtLeast(actor, workspaceId, WorkspaceRole.MEMBER);
        objectTypeRepo.findByIdAndWorkspaceId(typeId, workspaceId)
            .orElseThrow(() -> new RuntimeException("ObjectType not found: " + typeId));

        var stream = objectRepo.findByObjectTypeIdAndWorkspaceId(typeId, workspaceId).stream();

        if (search != null && !search.isBlank()) {
            String q = search.toLowerCase();
            stream = stream.filter(o -> o.getData() != null && o.getData().values().stream()
                .anyMatch(v -> v != null && v.toString().toLowerCase().contains(q)));
        }

        if (sortField != null && !sortField.isBlank()) {
            stream = stream.sorted((a, b) -> {
                Object av = a.getData() != null ? a.getData().get(sortField) : null;
                Object bv = b.getData() != null ? b.getData().get(sortField) : null;
                if (av == null && bv == null) return 0;
                if (av == null) return "desc".equalsIgnoreCase(sortOrder) ? 1 : -1;
                if (bv == null) return "desc".equalsIgnoreCase(sortOrder) ? -1 : 1;
                int cmp = av.toString().compareToIgnoreCase(bv.toString());
                return "desc".equalsIgnoreCase(sortOrder) ? -cmp : cmp;
            });
        }

        return stream.map(ObjectDto::from).toList();
    }

    public ObjectDto getById(Long workspaceId, Long typeId, Long objId, User actor) {
        permissionService.requireAtLeast(actor, workspaceId, WorkspaceRole.MEMBER);
        objectTypeRepo.findByIdAndWorkspaceId(typeId, workspaceId)
            .orElseThrow(() -> new RuntimeException("ObjectType not found: " + typeId));
        WorkspaceObject obj = objectRepo.findByIdAndWorkspaceId(objId, workspaceId)
            .orElseThrow(() -> new RuntimeException("Object not found: " + objId));
        return ObjectDto.from(obj);
    }

    @Transactional
    public ObjectDto update(Long workspaceId, Long typeId, Long objId, CreateObjectDto dto, User actor) {
        permissionService.requireAtLeast(actor, workspaceId, WorkspaceRole.ADMIN);
        objectTypeRepo.findByIdAndWorkspaceId(typeId, workspaceId)
            .orElseThrow(() -> new RuntimeException("ObjectType not found: " + typeId));
        WorkspaceObject obj = objectRepo.findByIdAndWorkspaceId(objId, workspaceId)
            .orElseThrow(() -> new RuntimeException("Object not found: " + objId));

        List<FieldDefinition> fields = fieldDefRepo.findByObjectTypeIdOrderByPosition(typeId);
        validateData(dto.data(), fields);

        obj.setData(dto.data() != null ? dto.data() : new java.util.HashMap<>());
        obj.setUpdatedAt(LocalDateTime.now());
        return ObjectDto.from(objectRepo.save(obj));
    }

    @Transactional
    public void delete(Long workspaceId, Long typeId, Long objId, User actor) {
        permissionService.requireAtLeast(actor, workspaceId, WorkspaceRole.ADMIN);
        objectTypeRepo.findByIdAndWorkspaceId(typeId, workspaceId)
            .orElseThrow(() -> new RuntimeException("ObjectType not found: " + typeId));
        WorkspaceObject obj = objectRepo.findByIdAndWorkspaceId(objId, workspaceId)
            .orElseThrow(() -> new RuntimeException("Object not found: " + objId));
        objectRepo.delete(obj);
    }

    void validateData(Map<String, Object> data, List<FieldDefinition> fields) {
        if (data == null) return;
        for (FieldDefinition field : fields) {
            Object value = data.get(field.getName());
            if (field.isRequired() && (value == null || value.toString().isBlank())) {
                throw new IllegalArgumentException("Field '" + field.getLabel() + "' is required");
            }
            if (value == null) continue;
            switch (field.getFieldType()) {
                case NUMBER -> {
                    if (!(value instanceof Number))
                        throw new IllegalArgumentException("Field '" + field.getLabel() + "' must be a number");
                }
                case DATE -> {
                    try { LocalDate.parse(value.toString()); }
                    catch (Exception e) {
                        throw new IllegalArgumentException("Field '" + field.getLabel() + "': invalid date format");
                    }
                }
                case SELECT -> {
                    if (field.getOptions() != null) {
                        @SuppressWarnings("unchecked")
                        List<String> allowed = (List<String>) field.getOptions().get("values");
                        if (allowed != null && !allowed.contains(value.toString()))
                            throw new IllegalArgumentException("Field '" + field.getLabel() + "': invalid value");
                    }
                }
                default -> { /* TEXT, BOOLEAN, RELATION — no extra validation */ }
            }
        }
    }
}
