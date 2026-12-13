package com.tradex.exchange.admin.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.tradex.exchange.wallet.model.Wallet;

public record AdminWalletResponse(

    Long walletId,
    Long userId,
    String userEmail,

    BigDecimal availableBalance,
    BigDecimal lockedBalance,
    BigDecimal totalBalance,

    String currency,

    Instant createdAt,
    Instant updatedAt

) {

    public static AdminWalletResponse from(
        Wallet wallet,
        String userEmail
    ) {

        return new AdminWalletResponse(

            wallet.getId(),
            wallet.getUserId(),
            userEmail,

            wallet.getAvailableBalance(),
            wallet.getLockedBalance(),
            wallet.getTotalBalance(),

            wallet.getCurrency(),

            wallet.getCreatedAt(),
            wallet.getUpdatedAt()

        );

    }

}