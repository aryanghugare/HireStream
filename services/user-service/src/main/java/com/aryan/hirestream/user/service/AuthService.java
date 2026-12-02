package com.aryan.hirestream.user.service;

import com.aryan.hirestream.common.enums.UserRole;
import com.aryan.hirestream.common.enums.UserStatus;
import com.aryan.hirestream.common.exception.ConflictException;
import com.aryan.hirestream.common.exception.ForbiddenException;
import com.aryan.hirestream.common.exception.UnauthorizedException;
import com.aryan.hirestream.user.dto.AuthResponse;
import com.aryan.hirestream.user.dto.LoginRequest;
import com.aryan.hirestream.user.dto.SignupRequest;
import com.aryan.hirestream.user.entity.User;
import com.aryan.hirestream.user.mapper.UserMapper;
import com.aryan.hirestream.user.repository.UserRepository;
import com.aryan.hirestream.user.security.JwtIssuer;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String INVALID_CREDENTIALS = "Invalid email or password";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtIssuer jwtIssuer;

    @Transactional
    public AuthResponse signup(SignupRequest req) {
        if (req.role() == UserRole.ROLE_ADMIN) {
            throw new ForbiddenException("Cannot sign up as admin");
        }
        String email = normalize(req.email());
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email is already registered");
        }

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(req.password()));
        user.setPhone(req.phone());
        user.setRole(req.role());
        user.setStatus(UserStatus.ACTIVE);
        user.setLastLoginAt(Instant.now());

        try {
            // flush now so a concurrent signup with the same email fails here (unique constraint)
            user = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("Email is already registered");
        }
        // Token is built from the SAVED user, so it carries the id and role.
        // (Reference bug: the signup token was built without the role.)
        return toAuthResponse(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest req) {
        User user = userRepository.findByEmail(normalize(req.email())).orElse(null);

        // Same message for unknown email and wrong password, so attackers can't probe which emails exist.
        if (user == null || !passwordEncoder.matches(req.password(), user.getPassword())) {
            throw new UnauthorizedException(INVALID_CREDENTIALS);
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ForbiddenException("Account is " + user.getStatus().name().toLowerCase(Locale.ROOT));
        }

        user.setLastLoginAt(Instant.now());
        return toAuthResponse(userRepository.save(user));
    }

    private AuthResponse toAuthResponse(User user) {
        return new AuthResponse(
                jwtIssuer.issue(user),
                "Bearer",
                jwtIssuer.expiresInSeconds(),
                UserMapper.toResponse(user)
        );
    }

    static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
