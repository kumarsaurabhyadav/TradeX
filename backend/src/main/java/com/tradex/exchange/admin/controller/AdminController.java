package com.tradex.exchange.admin.controller;

import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tradex.exchange.admin.dto.AdminDashboardResponse;
import com.tradex.exchange.admin.dto.AdminUserResponse;
import com.tradex.exchange.admin.service.AdminDashboardService;
import com.tradex.exchange.admin.service.AdminUserService;
import com.tradex.exchange.user.model.UserRole;
import com.tradex.exchange.user.model.UserStatus;

import lombok.RequiredArgsConstructor;


@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminDashboardService dashboardService;

    private final AdminUserService userService;


    // ==========================================
    // PLATFORM DASHBOARD
    // ==========================================

    @GetMapping("/dashboard")
    public AdminDashboardResponse getDashboard() {

        return dashboardService.getDashboard();

    }


    // ==========================================
    // USER MANAGEMENT
    // ==========================================

    @GetMapping("/users")
    public Page<AdminUserResponse> getUsers(

        @RequestParam(required = false)
        String search,

        @RequestParam(required = false)
        UserRole role,

        @RequestParam(required = false)
        UserStatus status,

        @RequestParam(defaultValue = "0")
        int page,

        @RequestParam(defaultValue = "20")
        int size

    ) {

        return userService.getUsers(

            search,

            role,

            status,

            page,

            size

        );

    }


    // ==========================================
    // INDIVIDUAL USER DETAILS
    // ==========================================

    @GetMapping("/users/{userId}")
    public AdminUserResponse getUserById(

        @PathVariable Long userId

    ) {

        return userService.getUserById(userId);

    }

}