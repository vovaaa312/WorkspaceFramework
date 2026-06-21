package com.example.workspacebackend.service;

import com.example.workspacebackend.dto.CreateObjectTypeDto;
import com.example.workspacebackend.dto.FieldDefinitionDto;
import com.example.workspacebackend.dto.ObjectTypeDto;
import com.example.workspacebackend.model.ObjectType;
import com.example.workspacebackend.model.User;
import com.example.workspacebackend.model.Workspace;
import com.example.workspacebackend.model.enums.FieldType;
import com.example.workspacebackend.model.enums.GlobalRole;
import com.example.workspacebackend.model.enums.WorkspaceRole;
import com.example.workspacebackend.repository.FieldDefinitionRepository;
import com.example.workspacebackend.repository.ObjectTypeRepository;
import com.example.workspacebackend.repository.WorkspaceObjectRepository;
import com.example.workspacebackend.repository.WorkspaceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ObjectTypeServiceTest {

    @Mock private ObjectTypeRepository objectTypeRepo;
    @Mock private FieldDefinitionRepository fieldDefRepo;
    @Mock private WorkspaceObjectRepository objectRepo;
    @Mock private WorkspaceRepository workspaceRepo;
    @Mock private PermissionService permissionService;

    private ObjectTypeService service;

    private User owner;
    private User member;
    private Workspace workspace;
    private ObjectType objectType;

    @BeforeEach
    void setUp() {
        service = new ObjectTypeService(objectTypeRepo, fieldDefRepo, objectRepo, workspaceRepo, permissionService);

        owner = User.builder().id(1L).email("owner@test.com").globalRole(GlobalRole.USER).build();
        member = User.builder().id(2L).email("member@test.com").globalRole(GlobalRole.USER).build();
        workspace = Workspace.builder().id(10L).name("WS").owner(owner).build();
        objectType = ObjectType.builder().id(5L).workspace(workspace).name("Task").icon("📋").createdBy(owner).build();
    }

    // --- create ---

    @Test
    void create_asAdmin_savesTypeAndFields() {
        when(workspaceRepo.findById(10L)).thenReturn(Optional.of(workspace));
        when(objectTypeRepo.save(any())).thenReturn(objectType);
        when(fieldDefRepo.findByObjectTypeIdOrderByPosition(5L)).thenReturn(List.of());

        FieldDefinitionDto fieldDto = new FieldDefinitionDto(null, "title", "Title", FieldType.TEXT, true, 0, null);
        CreateObjectTypeDto dto = new CreateObjectTypeDto("Task", "📋", List.of(fieldDto));

        ObjectTypeDto result = service.create(10L, dto, owner);

        assertThat(result).isNotNull();
        assertThat(result.name()).isEqualTo("Task");
        verify(objectTypeRepo).save(any(ObjectType.class));
        verify(fieldDefRepo).save(any());
    }

    @Test
    void create_asMember_throwsAccessDenied() {
        doThrow(new AccessDeniedException("Insufficient workspace role"))
            .when(permissionService).requireAtLeast(member, 10L, WorkspaceRole.ADMIN);

        assertThatThrownBy(() -> service.create(10L, new CreateObjectTypeDto("X", null, null), member))
            .isInstanceOf(AccessDeniedException.class);
        verify(objectTypeRepo, never()).save(any());
    }

    @Test
    void create_withNoFields_savesTypeWithEmptyFieldList() {
        when(workspaceRepo.findById(10L)).thenReturn(Optional.of(workspace));
        when(objectTypeRepo.save(any())).thenReturn(objectType);
        when(fieldDefRepo.findByObjectTypeIdOrderByPosition(5L)).thenReturn(List.of());

        ObjectTypeDto result = service.create(10L, new CreateObjectTypeDto("Task", null, null), owner);

        assertThat(result.fields()).isEmpty();
        verify(fieldDefRepo, never()).save(any());
    }

    // --- getByWorkspace ---

    @Test
    void getByWorkspace_asMember_returnsList() {
        when(objectTypeRepo.findByWorkspaceId(10L)).thenReturn(List.of(objectType));
        when(fieldDefRepo.findByObjectTypeIdOrderByPosition(5L)).thenReturn(List.of());

        List<ObjectTypeDto> result = service.getByWorkspace(10L, member);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).name()).isEqualTo("Task");
    }

    @Test
    void getByWorkspace_noAccess_throwsAccessDenied() {
        doThrow(new AccessDeniedException("Insufficient workspace role"))
            .when(permissionService).requireAtLeast(member, 10L, WorkspaceRole.MEMBER);

        assertThatThrownBy(() -> service.getByWorkspace(10L, member))
            .isInstanceOf(AccessDeniedException.class);
    }

    // --- getById ---

    @Test
    void getById_existingType_returnsDto() {
        when(objectTypeRepo.findByIdAndWorkspaceId(5L, 10L)).thenReturn(Optional.of(objectType));
        when(fieldDefRepo.findByObjectTypeIdOrderByPosition(5L)).thenReturn(List.of());

        ObjectTypeDto result = service.getById(10L, 5L, owner);

        assertThat(result.id()).isEqualTo(5L);
        assertThat(result.name()).isEqualTo("Task");
    }

    @Test
    void getById_notFound_throwsException() {
        when(objectTypeRepo.findByIdAndWorkspaceId(99L, 10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(10L, 99L, owner))
            .isInstanceOf(RuntimeException.class);
    }

    // --- update ---

    @Test
    void update_asAdmin_updatesNameAndFields() {
        when(objectTypeRepo.findByIdAndWorkspaceId(5L, 10L)).thenReturn(Optional.of(objectType));
        when(objectTypeRepo.save(any())).thenReturn(objectType);
        when(fieldDefRepo.findByObjectTypeIdOrderByPosition(5L)).thenReturn(List.of());

        FieldDefinitionDto fieldDto = new FieldDefinitionDto(null, "status", "Status", FieldType.SELECT, false, 0,
            java.util.Map.of("values", List.of("Open", "Done")));
        ObjectTypeDto result = service.update(10L, 5L, new CreateObjectTypeDto("Updated Task", "✅", List.of(fieldDto)), owner);

        verify(fieldDefRepo).deleteAllByObjectTypeId(5L);
        verify(fieldDefRepo).save(any());
        assertThat(result).isNotNull();
    }

    @Test
    void update_asMember_throwsAccessDenied() {
        doThrow(new AccessDeniedException("Insufficient workspace role"))
            .when(permissionService).requireAtLeast(member, 10L, WorkspaceRole.ADMIN);

        assertThatThrownBy(() -> service.update(10L, 5L, new CreateObjectTypeDto("X", null, null), member))
            .isInstanceOf(AccessDeniedException.class);
    }

    // --- delete ---

    @Test
    void delete_asOwner_deletesTypeAndChildren() {
        when(objectTypeRepo.findByIdAndWorkspaceId(5L, 10L)).thenReturn(Optional.of(objectType));

        service.delete(10L, 5L, owner);

        verify(objectRepo).deleteAllByObjectTypeId(5L);
        verify(fieldDefRepo).deleteAllByObjectTypeId(5L);
        verify(objectTypeRepo).delete(objectType);
    }

    @Test
    void delete_asAdmin_throwsAccessDenied() {
        doThrow(new AccessDeniedException("Insufficient workspace role"))
            .when(permissionService).requireOwner(member, 10L);

        assertThatThrownBy(() -> service.delete(10L, 5L, member))
            .isInstanceOf(AccessDeniedException.class);
        verify(objectTypeRepo, never()).delete(any());
    }

    @Test
    void delete_typeNotFound_throwsException() {
        when(objectTypeRepo.findByIdAndWorkspaceId(99L, 10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(10L, 99L, owner))
            .isInstanceOf(RuntimeException.class);
    }
}
