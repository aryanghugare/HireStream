package com.aryan.hirestream.user.service;

import com.aryan.hirestream.common.dto.UserResponse;
import com.aryan.hirestream.common.enums.UserRole;
import com.aryan.hirestream.common.enums.UserStatus;
import com.aryan.hirestream.common.exception.ResourceNotFoundException;
import com.aryan.hirestream.user.dto.UpdateProfileRequest;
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

class UserServiceTest {

    private UserRepository repo;
    private UserService service;
    private User user;

    @BeforeEach
    void setUp() {
        repo = mock(UserRepository.class);
        service = new UserService(repo);
        user = new User();
        user.setId(5L);
        user.setFullName("Old Name");
        user.setEmail("a@example.com");
        user.setPhone("111");
        user.setRole(UserRole.ROLE_JOB_SEEKER);
        user.setStatus(UserStatus.ACTIVE);
        when(repo.findById(5L)).thenReturn(Optional.of(user));
        when(repo.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void updateChangesOnlyProvidedFields() {
        UserResponse res = service.updateProfile(5L, new UpdateProfileRequest("New Name", null, null));

        assertThat(res.fullName()).isEqualTo("New Name");
        assertThat(res.phone()).isEqualTo("111"); // untouched
    }

    @Test
    void unknownUserIs404() {
        when(repo.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getProfile(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deletedUserCannotUseProfileButIsStillVisibleInternally() {
        user.setStatus(UserStatus.DELETED);

        assertThatThrownBy(() -> service.getProfile(5L)).isInstanceOf(ResourceNotFoundException.class);
        assertThat(service.getById(5L).fullName()).isEqualTo("Old Name");
    }
}
