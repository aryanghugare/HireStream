package com.aryan.hirestream.company.controller;

import com.aryan.hirestream.common.dto.ApiResponse;
import com.aryan.hirestream.common.dto.CompanyResponse;
import com.aryan.hirestream.common.dto.PageResponse;
import com.aryan.hirestream.common.enums.CompanyStatus;
import com.aryan.hirestream.common.enums.UserRole;
import com.aryan.hirestream.common.security.RoleGuard;
import com.aryan.hirestream.company.service.AdminCompanyService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * Admin-only (gateway requires ROLE_ADMIN for /api/admin/**; re-checked here).
 * (Reference: verify/deactivate were under /api/companies, open to any logged-in user.)
 */
@RestController
@RequestMapping("/api/admin/companies")
@RequiredArgsConstructor
public class AdminCompanyController {

    private final AdminCompanyService adminCompanyService;

    @GetMapping
    public ApiResponse<PageResponse<CompanyResponse>> list(@RequestHeader("X-User-Role") String role,
                                                           @RequestParam(required = false) CompanyStatus status,
                                                           @RequestParam(required = false) String keyword,
                                                           @RequestParam(defaultValue = "0") int page,
                                                           @RequestParam(defaultValue = "20") int size) {
        RoleGuard.require(role, UserRole.ROLE_ADMIN);
        return ApiResponse.ok(adminCompanyService.list(status, keyword, page, size));
    }

    @GetMapping("/{companyId}")
    public ApiResponse<CompanyResponse> get(@RequestHeader("X-User-Role") String role, @PathVariable Long companyId) {
        RoleGuard.require(role, UserRole.ROLE_ADMIN);
        return ApiResponse.ok(adminCompanyService.get(companyId));
    }

    @PatchMapping("/{companyId}/verify")
    public ApiResponse<CompanyResponse> verify(@RequestHeader("X-User-Role") String role, @PathVariable Long companyId) {
        RoleGuard.require(role, UserRole.ROLE_ADMIN);
        return ApiResponse.ok("Company verified", adminCompanyService.changeStatus(companyId, CompanyStatus.ACTIVE));
    }

    @PatchMapping("/{companyId}/reject")
    public ApiResponse<CompanyResponse> reject(@RequestHeader("X-User-Role") String role, @PathVariable Long companyId) {
        RoleGuard.require(role, UserRole.ROLE_ADMIN);
        return ApiResponse.ok("Company rejected", adminCompanyService.changeStatus(companyId, CompanyStatus.REJECTED));
    }

    @PatchMapping("/{companyId}/suspend")
    public ApiResponse<CompanyResponse> suspend(@RequestHeader("X-User-Role") String role, @PathVariable Long companyId) {
        RoleGuard.require(role, UserRole.ROLE_ADMIN);
        return ApiResponse.ok("Company suspended", adminCompanyService.changeStatus(companyId, CompanyStatus.SUSPENDED));
    }

    @PatchMapping("/{companyId}/reactivate")
    public ApiResponse<CompanyResponse> reactivate(@RequestHeader("X-User-Role") String role, @PathVariable Long companyId) {
        RoleGuard.require(role, UserRole.ROLE_ADMIN);
        return ApiResponse.ok("Company reactivated", adminCompanyService.changeStatus(companyId, CompanyStatus.ACTIVE));
    }
}
