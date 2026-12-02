package com.aryan.hirestream.user.service;

import com.aryan.hirestream.common.dto.UserResponse;
import com.aryan.hirestream.common.enums.UserStatus;
import com.aryan.hirestream.common.exception.ResourceNotFoundException;
import com.aryan.hirestream.user.dto.UpdateProfileRequest;
import com.aryan.hirestream.user.entity.User;
import com.aryan.hirestream.user.mapper.UserMapper;
import com.aryan.hirestream.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public UserResponse getProfile(Long userId) {
        return UserMapper.toResponse(findNotDeleted(userId));
    }

    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest req) {
        User user = findNotDeleted(userId);
        if (req.fullName() != null) user.setFullName(req.fullName().trim());
        if (req.phone() != null) user.setPhone(req.phone());
        if (req.profileImage() != null) user.setProfileImage(req.profileImage());
        return UserMapper.toResponse(userRepository.save(user));
    }

    /** For other services (Feign). Includes deleted users, e.g. so old applications still show a name. */
    @Transactional(readOnly = true)
    public UserResponse getById(Long userId) {
        return UserMapper.toResponse(find(userId));
    }

    User find(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id " + userId));
    }

    /** A deleted user's token may still be valid until it expires; treat them as gone. */
    private User findNotDeleted(Long userId) {
        User user = find(userId);
        if (user.getStatus() == UserStatus.DELETED) {
            throw new ResourceNotFoundException("User not found with id " + userId);
        }
        return user;
    }
}
