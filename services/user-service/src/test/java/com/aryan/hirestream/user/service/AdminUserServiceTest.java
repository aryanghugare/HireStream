package com.aryan.hirestream.user.service;

import com.aryan.hirestream.common.enums.UserRole;
import com.aryan.hirestream.common.enums.UserStatus;
import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.user.entity.User;
import com.aryan.hirestream.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdminUserServiceTest {

    private static final Long ADMIN_ID = 1L;

    private UserRepository repo;
    private AdminUserService service;

    @BeforeEach
    void setUp() {
        repo = mock(UserRepository.class);
        service = new AdminUserService(repo, new UserService(repo));
        when(repo.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private User user(Long id, UserRole role, UserStatus status) {
        User u = new User();
        u.setId(id);
        u.setFullName("U" + id);
        u.setEmail("u" + id + "@example.com");
        u.setRole(role);
        u.setStatus(status);
        when(repo.findById(id)).thenReturn(Optional.of(u));
        return u;
    }

    @Test
    void suspendThenActivate() {
        User u = user(2L, UserRole.ROLE_EMPLOYER, UserStatus.ACTIVE);

        assertThat(service.suspend(ADMIN_ID, 2L).status()).isEqualTo(UserStatus.SUSPENDED);
        assertThat(u.getSuspendedAt()).isNotNull();

        assertThat(service.activate(ADMIN_ID, 2L).status()).isEqualTo(UserStatus.ACTIVE);
        assertThat(u.getSuspendedAt()).isNull();
    }

    @Test
    void deleteIsSoft() {
        User u = user(2L, UserRole.ROLE_JOB_SEEKER, UserStatus.ACTIVE);

        assertThat(service.delete(ADMIN_ID, 2L).status()).isEqualTo(UserStatus.DELETED);
        assertThat(u.getDeletedAt()).isNotNull();
    }

    @Test
    void adminCannotChangeThemselvesOrOtherAdmins() {
        user(ADMIN_ID, UserRole.ROLE_ADMIN, UserStatus.ACTIVE);
        user(3L, UserRole.ROLE_ADMIN, UserStatus.ACTIVE);

        assertThatThrownBy(() -> service.suspend(ADMIN_ID, ADMIN_ID)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.delete(ADMIN_ID, 3L)).isInstanceOf(BadRequestException.class);
    }

    @Test
    void deletedUserCannotBeReactivated() {
        user(2L, UserRole.ROLE_JOB_SEEKER, UserStatus.DELETED);
        assertThatThrownBy(() -> service.activate(ADMIN_ID, 2L)).isInstanceOf(BadRequestException.class);
    }
}
