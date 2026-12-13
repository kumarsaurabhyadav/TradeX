package com.tradex.exchange.admin.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.tradex.exchange.admin.dto.AdminFinancialOverviewResponse;
import com.tradex.exchange.admin.service.AdminFinancialService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/admin/finance")
@RequiredArgsConstructor
public class AdminFinancialController {

    private final AdminFinancialService financialService;


    @GetMapping("/overview")
    public AdminFinancialOverviewResponse getOverview() {

        return financialService.getOverview();

    }

}