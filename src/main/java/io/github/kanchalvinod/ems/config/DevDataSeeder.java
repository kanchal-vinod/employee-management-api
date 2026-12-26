package io.github.kanchalvinod.ems.config;

import io.github.kanchalvinod.ems.entity.AppUser;
import io.github.kanchalvinod.ems.entity.Role;
import io.github.kanchalvinod.ems.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DevDataSeeder implements CommandLineRunner {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        createIfMissing("hr.admin", "HR Admin (demo)", Role.HR_ADMIN, "Admin@123");
        createIfMissing("manager", "Manager (demo)", Role.MANAGER, "Manager@123");
    }

    private void createIfMissing(String username, String fullName, Role role, String rawPassword) {
        String normalized = username.toLowerCase();
        if (appUserRepository.existsByUsername(normalized)) {
            return;   // already there, so do nothing
        }
        AppUser user = new AppUser();
        user.setUsername(normalized);
        user.setFullName(fullName);
        user.setRole(role);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        appUserRepository.save(user);
        log.info("Seeded demo user '{}' with role {}", normalized, role);
    }
}