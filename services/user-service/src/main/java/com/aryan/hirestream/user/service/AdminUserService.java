package com.aryan.hirestream.user.service;

import com.aryan.hirestream.common.dto.PageResponse;
import com.aryan.hirestream.common.dto.UserResponse;
import com.aryan.hirestream.common.enums.UserRole;
import com.aryan.hirestream.common.enums.UserStatus;
import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.user.entity.User;
import com.aryan.hirestream.user.mapper.UserMapper;
import com.aryan.hirestream.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AdminUserService {

    private static final int MAX_PAGE_SIZE = 100;

    private final UserRepository userRepository;
    private final UserService userService;

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(UserRole role, UserStatus status, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.from(userRepository.search(role, status, pageable), UserMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public UserResponse get(Long userId) {
        return UserMapper.toResponse(userService.find(userId));
    }

    @Transactional
    public UserResponse suspend(Long adminId, Long userId) {
        User user = modifiable(adminId, userId);
        user.setStatus(UserStatus.SUSPENDED);
        user.setSuspendedAt(Instant.now());
        return UserMapper.toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse activate(Long adminId, Long userId) {
        User user = modifiable(adminId, userId);
        user.setStatus(UserStatus.ACTIVE);
        user.setSuspendedAt(null);
        return UserMapper.toResponse(userRepository.save(user));
    }

    /** Soft delete: keeps the row because jobs/applications in other services reference this id. */
    @Transactional
    public UserResponse delete(Long adminId, Long userId) {
        User user = modifiable(adminId, userId);
        user.setStatus(UserStatus.DELETED);
        user.setDeletedAt(Instant.now());
        return UserMapper.toResponse(userRepository.save(user));
    }

    private User modifiable(Long adminId, Long userId) {
        if (adminId.equals(userId)) {
            throw new BadRequestException("You cannot change your own account status");
        }
        User user = userService.find(userId);
        if (user.getRole() == UserRole.ROLE_ADMIN) {
            throw new BadRequestException("Admin accounts cannot be changed here");
        }
        if (user.getStatus() == UserStatus.DELETED) {
            throw new BadRequestException("User is deleted");
        }
        return user;
    }
}
