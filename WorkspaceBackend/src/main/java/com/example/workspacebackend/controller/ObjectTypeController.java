package com.example.workspacebackend.controller;

import com.example.workspacebackend.dto.CreateObjectTypeDto;
import com.example.workspacebackend.dto.ObjectTypeDto;
import com.example.workspacebackend.model.User;
import com.example.workspacebackend.service.ObjectTypeService;
import com.example.workspacebackend.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/workspaces/{wsId}/types")
@RequiredArgsConstructor
public class ObjectTypeController {

    private final ObjectTypeService objectTypeService;
    private final UserService userService;

    @GetMapping
    public List<ObjectTypeDto> list(
        @PathVariable Long wsId,
        @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userService.findByEmail(principal.getUsername());
        return objectTypeService.getByWorkspace(wsId, user);
    }

    @GetMapping("/{typeId}")
    public ObjectTypeDto get(
        @PathVariable Long wsId,
        @PathVariable Long typeId,
        @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userService.findByEmail(principal.getUsername());
        return objectTypeService.getById(wsId, typeId, user);
    }

    @PostMapping
    public ResponseEntity<ObjectTypeDto> create(
        @PathVariable Long wsId,
        @Valid @RequestBody CreateObjectTypeDto dto,
        @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userService.findByEmail(principal.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(objectTypeService.create(wsId, dto, user));
    }

    @PutMapping("/{typeId}")
    public ObjectTypeDto update(
        @PathVariable Long wsId,
        @PathVariable Long typeId,
        @Valid @RequestBody CreateObjectTypeDto dto,
        @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userService.findByEmail(principal.getUsername());
        return objectTypeService.update(wsId, typeId, dto, user);
    }

    @DeleteMapping("/{typeId}")
    public ResponseEntity<Void> delete(
        @PathVariable Long wsId,
        @PathVariable Long typeId,
        @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userService.findByEmail(principal.getUsername());
        objectTypeService.delete(wsId, typeId, user);
        return ResponseEntity.noContent().build();
    }
}
