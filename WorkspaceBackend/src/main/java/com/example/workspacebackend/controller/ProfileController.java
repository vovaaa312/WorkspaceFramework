package com.example.workspacebackend.controller;

import com.example.workspacebackend.config.JwtService;
import com.example.workspacebackend.dto.ProfileDto;
import com.example.workspacebackend.dto.UpdateEmailDto;
import com.example.workspacebackend.dto.UpdatePasswordDto;
import com.example.workspacebackend.model.User;
import com.example.workspacebackend.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final UserService userService;
    private final JwtService jwtService;

    @GetMapping
    public ProfileDto get(@AuthenticationPrincipal UserDetails principal) {
        return ProfileDto.from(userService.findByEmail(principal.getUsername()));
    }

    @PutMapping("/email")
    public ResponseEntity<ProfileDto> updateEmail(
        @Valid @RequestBody UpdateEmailDto dto,
        @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userService.findByEmail(principal.getUsername());
        User updated = userService.updateEmail(user, dto.newEmail(), dto.password());
        String newToken = jwtService.generateToken(updated);
        return ResponseEntity.ok()
            .header("X-New-Token", newToken)
            .body(ProfileDto.from(updated));
    }

    @PutMapping("/password")
    public ResponseEntity<Void> updatePassword(
        @Valid @RequestBody UpdatePasswordDto dto,
        @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userService.findByEmail(principal.getUsername());
        userService.updatePassword(user, dto.currentPassword(), dto.newPassword());
        return ResponseEntity.noContent().build();
    }
}
