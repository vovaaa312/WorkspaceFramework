package com.example.workspacebackend.controller;

import com.example.workspacebackend.dto.AdminUserDto;
import com.example.workspacebackend.dto.AdminWorkspaceDto;
import com.example.workspacebackend.dto.UpdateUserRoleDto;
import com.example.workspacebackend.model.User;
import com.example.workspacebackend.repository.UserRepository;
import com.example.workspacebackend.repository.WorkspaceMemberRepository;
import com.example.workspacebackend.repository.WorkspaceRepository;
import com.example.workspacebackend.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserRepository userRepository;
    private final UserService userService;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository memberRepository;

    @GetMapping("/users")
    public List<AdminUserDto> listUsers() {
        return userRepository.findAll().stream()
            .map(AdminUserDto::from)
            .toList();
    }

    @PutMapping("/users/{id}/role")
    public AdminUserDto updateUserRole(
        @PathVariable Long id,
        @Valid @RequestBody UpdateUserRoleDto dto
    ) {
        User user = userService.findById(id);
        user.setGlobalRole(dto.globalRole());
        return AdminUserDto.from(userRepository.save(user));
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/workspaces")
    public List<AdminWorkspaceDto> listWorkspaces() {
        return workspaceRepository.findAll().stream()
            .map(ws -> AdminWorkspaceDto.from(ws, memberRepository.countByWorkspaceId(ws.getId())))
            .toList();
    }

    @GetMapping("/stats")
    public StatsResponse stats() {
        return new StatsResponse(userRepository.count(), workspaceRepository.count());
    }

    record StatsResponse(long users, long workspaces) {}
}
