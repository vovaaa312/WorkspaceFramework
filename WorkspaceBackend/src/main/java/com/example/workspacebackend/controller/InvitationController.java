package com.example.workspacebackend.controller;

import com.example.workspacebackend.dto.InvitationDto;
import com.example.workspacebackend.model.User;
import com.example.workspacebackend.service.InvitationService;
import com.example.workspacebackend.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/invitations")
@RequiredArgsConstructor
public class InvitationController {

    private final InvitationService invitationService;
    private final UserService userService;

    @GetMapping
    public List<InvitationDto> getPending(@AuthenticationPrincipal UserDetails principal) {
        User user = userService.findByEmail(principal.getUsername());
        return invitationService.getPendingForUser(user).stream()
            .map(InvitationDto::from)
            .toList();
    }

    @PostMapping("/{id}/accept")
    public ResponseEntity<Void> accept(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userService.findByEmail(principal.getUsername());
        invitationService.accept(id, user);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/decline")
    public ResponseEntity<Void> decline(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userService.findByEmail(principal.getUsername());
        invitationService.decline(id, user);
        return ResponseEntity.ok().build();
    }
}
