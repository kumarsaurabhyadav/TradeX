package com.tradex.exchange.admin.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record AdminWalletReconciliationResponse(

    Long walletId,
    Long userId,

    BigDecimal walletAvailableBalance,
    BigDecimal ledgerAvailableBalance,
    BigDecimal availableDifference,

    BigDecimal walletLockedBalance,
    BigDecimal ledgerLockedBalance,
    BigDecimal lockedDifference,

    boolean availableMatched,
    boolean lockedMatched,
    boolean reconciled,

    Instant checkedAt

) {}