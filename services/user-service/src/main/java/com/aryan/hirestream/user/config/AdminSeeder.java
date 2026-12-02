package com.aryan.hirestream.user.config;

import com.aryan.hirestream.common.enums.UserRole;
import com.aryan.hirestream.common.enums.UserStatus;
import com.aryan.hirestream.user.entity.User;
import com.aryan.hirestream.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Admins cannot sign up, so the first admin is created here from ADMIN_EMAIL / ADMIN_PASSWORD.
 * (Reference hardcoded the admin's email and password in this class.)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminSeeder implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${hirestream.admin.email:}")
    private String email;

    @Value("${hirestream.admin.password:}")
    private String password;

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || password.isBlank()) {
            log.info("ADMIN_EMAIL/ADMIN_PASSWORD not set, skipping admin seeding");
            return;
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(normalized)) {
            return;
        }
        User admin = new User();
        admin.setFullName("Administrator");
        admin.setEmail(normalized);
        admin.setPassword(passwordEncoder.encode(password));
        admin.setRole(UserRole.ROLE_ADMIN);
        admin.setStatus(UserStatus.ACTIVE);
        userRepository.save(admin);
        log.info("Created admin account {}", normalized);
    }
}
