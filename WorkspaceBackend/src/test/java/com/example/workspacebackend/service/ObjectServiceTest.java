package com.example.workspacebackend.service;

import com.example.workspacebackend.dto.CreateObjectDto;
import com.example.workspacebackend.dto.ObjectDto;
import com.example.workspacebackend.model.*;
import com.example.workspacebackend.model.enums.FieldType;
import com.example.workspacebackend.model.enums.GlobalRole;
import com.example.workspacebackend.model.enums.WorkspaceRole;
import com.example.workspacebackend.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ObjectServiceTest {

    @Mock private WorkspaceObjectRepository objectRepo;
    @Mock private ObjectTypeRepository objectTypeRepo;
    @Mock private FieldDefinitionRepository fieldDefRepo;
    @Mock private WorkspaceRepository workspaceRepo;
    @Mock private PermissionService permissionService;

    private ObjectService service;

    private User owner;
    private User member;
    private Workspace workspace;
    private ObjectType objectType;
    private WorkspaceObject workspaceObject;

    @BeforeEach
    void setUp() {
        service = new ObjectService(objectRepo, objectTypeRepo, fieldDefRepo, workspaceRepo, permissionService);

        owner = User.builder().id(1L).email("owner@test.com").globalRole(GlobalRole.USER).build();
        member = User.builder().id(2L).email("member@test.com").globalRole(GlobalRole.USER).build();
        workspace = Workspace.builder().id(10L).name("WS").owner(owner).build();
        objectType = ObjectType.builder().id(5L).workspace(workspace).name("Task").build();
        workspaceObject = WorkspaceObject.builder()
            .id(20L).objectType(objectType).workspace(workspace).createdBy(owner)
            .data(Map.of("title", "Test task"))
            .build();
    }

    // --- create ---

    @Test
    void create_withValidData_savesObject() {
        when(objectTypeRepo.findByIdAndWorkspaceId(5L, 10L)).thenReturn(Optional.of(objectType));
        when(workspaceRepo.findById(10L)).thenReturn(Optional.of(workspace));
        when(fieldDefRepo.findByObjectTypeIdOrderByPosition(5L)).thenReturn(List.of());
        when(objectRepo.save(any())).thenReturn(workspaceObject);

        ObjectDto result = service.create(10L, 5L, new CreateObjectDto(Map.of("title", "Test task")), owner);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(20L);
        verify(objectRepo).save(any(WorkspaceObject.class));
    }

    @Test
    void create_asMember_throwsAccessDenied() {
        doThrow(new AccessDeniedException("Insufficient workspace role"))
            .when(permissionService).requireAtLeast(member, 10L, WorkspaceRole.ADMIN);

        assertThatThrownBy(() -> service.create(10L, 5L, new CreateObjectDto(Map.of()), member))
            .isInstanceOf(AccessDeniedException.class);
        verify(objectRepo, never()).save(any());
    }

    @Test
    void create_typeNotFound_throwsException() {
        when(objectTypeRepo.findByIdAndWorkspaceId(99L, 10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(10L, 99L, new CreateObjectDto(Map.of()), owner))
            .isInstanceOf(RuntimeException.class);
    }

    // --- getByType ---

    @Test
    void getByType_asMember_returnsList() {
        when(objectTypeRepo.findByIdAndWorkspaceId(5L, 10L)).thenReturn(Optional.of(objectType));
        when(objectRepo.findByObjectTypeIdAndWorkspaceId(5L, 10L)).thenReturn(List.of(workspaceObject));

        List<ObjectDto> result = service.getByType(10L, 5L, member, null, null, null);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo(20L);
    }

    @Test
    void getByType_withSearch_filtersResults() {
        when(objectTypeRepo.findByIdAndWorkspaceId(5L, 10L)).thenReturn(Optional.of(objectType));
        when(objectRepo.findByObjectTypeIdAndWorkspaceId(5L, 10L)).thenReturn(List.of(workspaceObject));

        List<ObjectDto> result = service.getByType(10L, 5L, member, "test", null, null);
        assertThat(result).hasSize(1);

        List<ObjectDto> noMatch = service.getByType(10L, 5L, member, "xyz_nomatch", null, null);
        assertThat(noMatch).isEmpty();
    }

    @Test
    void getByType_withSort_returnsOrdered() {
        WorkspaceObject obj2 = WorkspaceObject.builder()
            .id(21L).objectType(objectType).workspace(workspace).createdBy(owner)
            .data(Map.of("title", "Alpha task"))
            .build();
        when(objectTypeRepo.findByIdAndWorkspaceId(5L, 10L)).thenReturn(Optional.of(objectType));
        when(objectRepo.findByObjectTypeIdAndWorkspaceId(5L, 10L))
            .thenReturn(List.of(workspaceObject, obj2));

        List<ObjectDto> asc = service.getByType(10L, 5L, member, null, "title", "asc");
        assertThat(asc.get(0).data().get("title")).isEqualTo("Alpha task");

        List<ObjectDto> desc = service.getByType(10L, 5L, member, null, "title", "desc");
        assertThat(desc.get(0).data().get("title")).isEqualTo("Test task");
    }

    // --- delete ---

    @Test
    void delete_asAdmin_deletesObject() {
        when(objectTypeRepo.findByIdAndWorkspaceId(5L, 10L)).thenReturn(Optional.of(objectType));
        when(objectRepo.findByIdAndWorkspaceId(20L, 10L)).thenReturn(Optional.of(workspaceObject));

        service.delete(10L, 5L, 20L, owner);

        verify(objectRepo).delete(workspaceObject);
    }

    @Test
    void delete_asMember_throwsAccessDenied() {
        doThrow(new AccessDeniedException("Insufficient workspace role"))
            .when(permissionService).requireAtLeast(member, 10L, WorkspaceRole.ADMIN);

        assertThatThrownBy(() -> service.delete(10L, 5L, 20L, member))
            .isInstanceOf(AccessDeniedException.class);
        verify(objectRepo, never()).delete(any());
    }

    // --- validateData ---

    @Test
    void validateData_requiredFieldMissing_throwsException() {
        FieldDefinition requiredField = FieldDefinition.builder()
            .name("title").label("Title").fieldType(FieldType.TEXT).required(true).build();

        assertThatThrownBy(() -> service.validateData(Map.of(), List.of(requiredField)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Title");
    }

    @Test
    void validateData_invalidNumber_throwsException() {
        FieldDefinition numField = FieldDefinition.builder()
            .name("amount").label("Amount").fieldType(FieldType.NUMBER).required(false).build();

        assertThatThrownBy(() -> service.validateData(Map.of("amount", "not-a-number"), List.of(numField)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Amount");
    }

    @Test
    void validateData_invalidDate_throwsException() {
        FieldDefinition dateField = FieldDefinition.builder()
            .name("due").label("Due Date").fieldType(FieldType.DATE).required(false).build();

        assertThatThrownBy(() -> service.validateData(Map.of("due", "not-a-date"), List.of(dateField)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Due Date");
    }

    @Test
    void validateData_invalidSelectValue_throwsException() {
        FieldDefinition selectField = FieldDefinition.builder()
            .name("status").label("Status").fieldType(FieldType.SELECT).required(false)
            .options(Map.of("values", List.of("Open", "Done")))
            .build();

        assertThatThrownBy(() -> service.validateData(Map.of("status", "Unknown"), List.of(selectField)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Status");
    }

    @Test
    void validateData_validSelectValue_doesNotThrow() {
        FieldDefinition selectField = FieldDefinition.builder()
            .name("status").label("Status").fieldType(FieldType.SELECT).required(false)
            .options(Map.of("values", List.of("Open", "Done")))
            .build();

        assertThatCode(() -> service.validateData(Map.of("status", "Open"), List.of(selectField)))
            .doesNotThrowAnyException();
    }

    @Test
    void validateData_validDate_doesNotThrow() {
        FieldDefinition dateField = FieldDefinition.builder()
            .name("due").label("Due Date").fieldType(FieldType.DATE).required(false).build();

        assertThatCode(() -> service.validateData(Map.of("due", "2026-12-31"), List.of(dateField)))
            .doesNotThrowAnyException();
    }

    @Test
    void validateData_nullData_doesNotThrow() {
        assertThatCode(() -> service.validateData(null, List.of()))
            .doesNotThrowAnyException();
    }
}
