package com.tradex.exchange.admin.controller;

import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tradex.exchange.admin.dto.AdminWalletReconciliationResponse;
import com.tradex.exchange.admin.dto.AdminWalletResponse;
import com.tradex.exchange.admin.service.AdminWalletService;
import com.tradex.exchange.ledger.dto.LedgerResponse;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/admin/wallets")
@RequiredArgsConstructor
public class AdminWalletController {

    private final AdminWalletService walletService;


    // ==========================================
    // ALL WALLETS
    // ==========================================

    @GetMapping
    public Page<AdminWalletResponse> getWallets(

        @RequestParam(required = false)
        Long userId,

        @RequestParam(defaultValue = "0")
        int page,

        @RequestParam(defaultValue = "20")
        int size

    ) {

        return walletService.getWallets(

            userId,
            page,
            size

        );

    }


    // ==========================================
    // WALLET DETAILS
    // ==========================================

    @GetMapping("/{walletId}")
    public AdminWalletResponse getWalletById(

        @PathVariable Long walletId

    ) {

        return walletService.getWalletById(
            walletId
        );

    }


    // ==========================================
    // LEDGER TRANSACTIONS
    // ==========================================

    @GetMapping("/{walletId}/ledger")
    public Page<LedgerResponse> getWalletHistory(

        @PathVariable Long walletId,

        @RequestParam(defaultValue = "0")
        int page,

        @RequestParam(defaultValue = "20")
        int size

    ) {

        return walletService.getWalletHistory(

            walletId,
            page,
            size

        );

    }


    // ==========================================
    // RECONCILIATION
    // ==========================================

    @GetMapping("/{walletId}/reconcile")
    public AdminWalletReconciliationResponse reconcileWallet(

        @PathVariable Long walletId

    ) {

        return walletService.reconcileWallet(
            walletId
        );

    }

}