package com.aryan.hirestream.user.controller;

import com.aryan.hirestream.common.dto.ApiResponse;
import com.aryan.hirestream.common.dto.PageResponse;
import com.aryan.hirestream.common.dto.UserResponse;
import com.aryan.hirestream.common.enums.UserRole;
import com.aryan.hirestream.common.enums.UserStatus;
import com.aryan.hirestream.common.exception.ForbiddenException;
import com.aryan.hirestream.user.service.AdminUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * Admin-only user management. The gateway already requires ROLE_ADMIN for /api/admin/**;
 * the role is checked again here (defence in depth) in case the service is reached directly.
 * (Reference exposed suspend/activate/delete under /api/users/**, open to ANY logged-in user.)
 */
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService adminUserService;

    @GetMapping
    public ApiResponse<PageResponse<UserResponse>> list(@RequestHeader("X-User-Role") String callerRole,
                                                        @RequestParam(required = false) UserRole role,
                                                        @RequestParam(required = false) UserStatus status,
                                                        @RequestParam(defaultValue = "0") int page,
                                                        @RequestParam(defaultValue = "20") int size) {
        requireAdmin(callerRole);
        return ApiResponse.ok(adminUserService.list(role, status, page, size));
    }

    @GetMapping("/{userId}")
    public ApiResponse<UserResponse> get(@RequestHeader("X-User-Role") String role, @PathVariable Long userId) {
        requireAdmin(role);
        return ApiResponse.ok(adminUserService.get(userId));
    }

    @PatchMapping("/{userId}/suspend")
    public ApiResponse<UserResponse> suspend(@RequestHeader("X-User-Role") String role,
                                             @RequestHeader("X-User-Id") Long adminId,
                                             @PathVariable Long userId) {
        requireAdmin(role);
        return ApiResponse.ok("User suspended", adminUserService.suspend(adminId, userId));
    }

    @PatchMapping("/{userId}/activate")
    public ApiResponse<UserResponse> activate(@RequestHeader("X-User-Role") String role,
                                              @RequestHeader("X-User-Id") Long adminId,
                                              @PathVariable Long userId) {
        requireAdmin(role);
        return ApiResponse.ok("User activated", adminUserService.activate(adminId, userId));
    }

    @DeleteMapping("/{userId}")
    public ApiResponse<UserResponse> delete(@RequestHeader("X-User-Role") String role,
                                            @RequestHeader("X-User-Id") Long adminId,
                                            @PathVariable Long userId) {
        requireAdmin(role);
        return ApiResponse.ok("User deleted", adminUserService.delete(adminId, userId));
    }

    private static void requireAdmin(String role) {
        if (!UserRole.ROLE_ADMIN.name().equals(role)) {
            throw new ForbiddenException("Admin access required");
        }
    }
}
