package com.aryan.hirestream.company.controller;

import com.aryan.hirestream.common.dto.ApiResponse;
import com.aryan.hirestream.common.dto.CompanyResponse;
import com.aryan.hirestream.common.dto.PageResponse;
import com.aryan.hirestream.common.enums.IndustryType;
import com.aryan.hirestream.common.enums.UserRole;
import com.aryan.hirestream.common.security.RoleGuard;
import com.aryan.hirestream.company.dto.CompanyRequest;
import com.aryan.hirestream.company.service.CompanyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/companies")
@RequiredArgsConstructor
public class CompanyController {

    private final CompanyService companyService;

    /** Employer creates their company (one per employer). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CompanyResponse> create(@RequestHeader("X-User-Id") Long userId,
                                               @RequestHeader("X-User-Role") String role,
                                               @Valid @RequestBody CompanyRequest req) {
        RoleGuard.require(role, UserRole.ROLE_EMPLOYER);
        return ApiResponse.ok("Company created, pending admin verification", companyService.create(userId, req));
    }

    @GetMapping("/my")
    public ApiResponse<CompanyResponse> mine(@RequestHeader("X-User-Id") Long userId,
                                             @RequestHeader("X-User-Role") String role) {
        RoleGuard.require(role, UserRole.ROLE_EMPLOYER);
        return ApiResponse.ok(companyService.getMine(userId));
    }

    @PutMapping("/my")
    public ApiResponse<CompanyResponse> updateMine(@RequestHeader("X-User-Id") Long userId,
                                                   @RequestHeader("X-User-Role") String role,
                                                   @Valid @RequestBody CompanyRequest req) {
        RoleGuard.require(role, UserRole.ROLE_EMPLOYER);
        return ApiResponse.ok("Company updated", companyService.updateMine(userId, req));
    }

    /** Browse verified companies (any logged-in user). */
    @GetMapping
    public ApiResponse<PageResponse<CompanyResponse>> search(@RequestParam(required = false) String keyword,
                                                             @RequestParam(required = false) IndustryType industry,
                                                             @RequestParam(defaultValue = "0") int page,
                                                             @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(companyService.searchActive(keyword, industry, page, size));
    }

    @GetMapping("/{companyId}")
    public ApiResponse<CompanyResponse> get(@RequestHeader("X-User-Id") Long userId, @PathVariable Long companyId) {
        return ApiResponse.ok(companyService.getVisible(companyId, userId));
    }
}
