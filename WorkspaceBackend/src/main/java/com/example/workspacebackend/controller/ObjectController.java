package com.example.workspacebackend.controller;

import com.example.workspacebackend.dto.CreateObjectDto;
import com.example.workspacebackend.dto.ObjectDto;
import com.example.workspacebackend.model.User;
import com.example.workspacebackend.service.ObjectService;
import com.example.workspacebackend.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/workspaces/{wsId}/types/{typeId}/objects")
@RequiredArgsConstructor
public class ObjectController {

    private final ObjectService objectService;
    private final UserService userService;

    @GetMapping
    public List<ObjectDto> list(
        @PathVariable Long wsId,
        @PathVariable Long typeId,
        @RequestParam(required = false) String search,
        @RequestParam(required = false) String sortField,
        @RequestParam(required = false, defaultValue = "asc") String sortOrder,
        @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userService.findByEmail(principal.getUsername());
        return objectService.getByType(wsId, typeId, user, search, sortField, sortOrder);
    }

    @GetMapping("/{objId}")
    public ObjectDto get(
        @PathVariable Long wsId,
        @PathVariable Long typeId,
        @PathVariable Long objId,
        @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userService.findByEmail(principal.getUsername());
        return objectService.getById(wsId, typeId, objId, user);
    }

    @PostMapping
    public ResponseEntity<ObjectDto> create(
        @PathVariable Long wsId,
        @PathVariable Long typeId,
        @RequestBody CreateObjectDto dto,
        @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userService.findByEmail(principal.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(objectService.create(wsId, typeId, dto, user));
    }

    @PutMapping("/{objId}")
    public ObjectDto update(
        @PathVariable Long wsId,
        @PathVariable Long typeId,
        @PathVariable Long objId,
        @RequestBody CreateObjectDto dto,
        @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userService.findByEmail(principal.getUsername());
        return objectService.update(wsId, typeId, objId, dto, user);
    }

    @DeleteMapping("/{objId}")
    public ResponseEntity<Void> delete(
        @PathVariable Long wsId,
        @PathVariable Long typeId,
        @PathVariable Long objId,
        @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userService.findByEmail(principal.getUsername());
        objectService.delete(wsId, typeId, objId, user);
        return ResponseEntity.noContent().build();
    }
}
