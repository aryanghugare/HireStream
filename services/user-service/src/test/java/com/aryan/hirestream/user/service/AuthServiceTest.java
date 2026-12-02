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
import com.aryan.hirestream.user.repository.UserRepository;
import com.aryan.hirestream.user.security.JwtIssuer;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    private static final String SECRET = "test-secret-that-is-definitely-longer-than-32-bytes";

    private UserRepository repo;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4); // low cost = fast tests
    private AuthService service;

    @BeforeEach
    void setUp() {
        repo = mock(UserRepository.class);
        service = new AuthService(repo, encoder, new JwtIssuer(SECRET, Duration.ofHours(1)));
        // simulate the DB assigning an id on save
        when(repo.saveAndFlush(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(7L);
            return u;
        });
        when(repo.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private static Claims claims(String token) {
        return Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .build().parseSignedClaims(token).getPayload();
    }

    private User existingUser(UserStatus status) {
        User u = new User();
        u.setId(3L);
        u.setFullName("Riya");
        u.setEmail("riya@example.com");
        u.setPassword(encoder.encode("correct-password"));
        u.setRole(UserRole.ROLE_EMPLOYER);
        u.setStatus(status);
        return u;
    }

    @Test
    void signupTokenCarriesIdEmailAndRole() {
        AuthResponse res = service.signup(new SignupRequest("Aryan", "Aryan@Example.com ", "password123", null, UserRole.ROLE_JOB_SEEKER));

        Claims c = claims(res.token());
        assertThat(c.getSubject()).isEqualTo("7");
        assertThat(c.get("email", String.class)).isEqualTo("aryan@example.com");
        assertThat(c.get("role", String.class)).isEqualTo("ROLE_JOB_SEEKER"); // reference bug: role was empty
        assertThat(res.user().email()).isEqualTo("aryan@example.com");
    }

    @Test
    void signupStoresBcryptHashNotRawPassword() {
        service.signup(new SignupRequest("Aryan", "a@example.com", "password123", null, UserRole.ROLE_EMPLOYER));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(repo).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getPassword()).isNotEqualTo("password123").startsWith("$2");
        assertThat(encoder.matches("password123", saved.getValue().getPassword())).isTrue();
    }

    @Test
    void cannotSignUpAsAdmin() {
        assertThatThrownBy(() -> service.signup(new SignupRequest("X", "x@example.com", "password123", null, UserRole.ROLE_ADMIN)))
                .isInstanceOf(ForbiddenException.class);
        verify(repo, never()).saveAndFlush(any());
    }

    @Test
    void duplicateEmailIsConflict() {
        when(repo.existsByEmail("a@example.com")).thenReturn(true);
        assertThatThrownBy(() -> service.signup(new SignupRequest("A", "A@example.com", "password123", null, UserRole.ROLE_JOB_SEEKER)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void concurrentDuplicateCaughtByUniqueConstraintIsConflict() {
        when(repo.saveAndFlush(any(User.class))).thenThrow(new DataIntegrityViolationException("uk_email"));
        assertThatThrownBy(() -> service.signup(new SignupRequest("A", "a@example.com", "password123", null, UserRole.ROLE_JOB_SEEKER)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void loginSuccessReturnsTokenAndUpdatesLastLogin() {
        User u = existingUser(UserStatus.ACTIVE);
        when(repo.findByEmail("riya@example.com")).thenReturn(Optional.of(u));

        AuthResponse res = service.login(new LoginRequest(" RIYA@example.com", "correct-password"));

        assertThat(claims(res.token()).get("role", String.class)).isEqualTo("ROLE_EMPLOYER");
        assertThat(u.getLastLoginAt()).isNotNull();
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveSameError() {
        when(repo.findByEmail("riya@example.com")).thenReturn(Optional.of(existingUser(UserStatus.ACTIVE)));
        when(repo.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest("riya@example.com", "wrong-password")))
                .isInstanceOf(UnauthorizedException.class).hasMessage("Invalid email or password");
        assertThatThrownBy(() -> service.login(new LoginRequest("nobody@example.com", "whatever")))
                .isInstanceOf(UnauthorizedException.class).hasMessage("Invalid email or password");
    }

    @Test
    void suspendedOrDeletedUserCannotLogIn() {
        when(repo.findByEmail("riya@example.com"))
                .thenReturn(Optional.of(existingUser(UserStatus.SUSPENDED)))
                .thenReturn(Optional.of(existingUser(UserStatus.DELETED)));

        assertThatThrownBy(() -> service.login(new LoginRequest("riya@example.com", "correct-password")))
                .isInstanceOf(ForbiddenException.class).hasMessage("Account is suspended");
        assertThatThrownBy(() -> service.login(new LoginRequest("riya@example.com", "correct-password")))
                .isInstanceOf(ForbiddenException.class).hasMessage("Account is deleted");
    }
}
