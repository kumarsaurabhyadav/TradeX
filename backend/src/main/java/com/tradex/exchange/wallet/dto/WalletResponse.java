package com.tradex.exchange.wallet.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.tradex.exchange.wallet.model.Wallet;

public record WalletResponse(

    Long walletId,

    Long userId,

    BigDecimal availableBalance,

    BigDecimal lockedBalance,

    BigDecimal totalBalance,

    String currency,

    Instant createdAt,

    Instant updatedAt

) {

    public static WalletResponse from(Wallet wallet) {

        return new WalletResponse(

            wallet.getId(),

            wallet.getUserId(),

            wallet.getAvailableBalance(),

            wallet.getLockedBalance(),

            wallet.getTotalBalance(),

            wallet.getCurrency(),

            wallet.getCreatedAt(),

            wallet.getUpdatedAt()
        );
    }
}