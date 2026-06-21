package com.example.workspacebackend.config;

import com.example.workspacebackend.model.User;
import com.example.workspacebackend.model.enums.GlobalRole;
import com.example.workspacebackend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.existsByEmail("admin@mail.com")) return;

        userRepository.save(User.builder()
            .email("admin@mail.com")
            .passwordHash(passwordEncoder.encode("admin"))
            .globalRole(GlobalRole.SUPER_ADMIN)
            .build());
    }
}
