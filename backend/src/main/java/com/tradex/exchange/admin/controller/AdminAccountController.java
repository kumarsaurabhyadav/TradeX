package com.tradex.exchange.admin.controller;

import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tradex.exchange.admin.dto.AdminAuditLogResponse;
import com.tradex.exchange.admin.dto.AdminUserResponse;
import com.tradex.exchange.admin.dto.UpdateUserStatusRequest;
import com.tradex.exchange.admin.service.AdminAccountService;
import com.tradex.exchange.admin.service.AdminAuditService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminAccountController {

    private final AdminAccountService accountService;

    private final AdminAuditService auditService;


    // ==========================================
    // UPDATE USER STATUS
    // ==========================================

    @PatchMapping("/users/{userId}/status")
    public AdminUserResponse updateUserStatus(

        @PathVariable Long userId,

        @Valid
        @RequestBody UpdateUserStatusRequest request,

        Authentication authentication

    ) {

        return accountService.updateUserStatus(

            authentication.getName(),
            userId,
            request

        );

    }


    // ==========================================
    // GET ADMIN AUDIT HISTORY
    // ==========================================

    @GetMapping("/audit-logs")
    public Page<AdminAuditLogResponse> getAuditLogs(

        @RequestParam(required = false)
        Long adminUserId,

        @RequestParam(required = false)
        String targetType,

        @RequestParam(required = false)
        Long targetId,

        @RequestParam(defaultValue = "0")
        int page,

        @RequestParam(defaultValue = "20")
        int size

    ) {

        return auditService.getAuditLogs(

            adminUserId,
            targetType,
            targetId,
            page,
            size

        );

    }

}