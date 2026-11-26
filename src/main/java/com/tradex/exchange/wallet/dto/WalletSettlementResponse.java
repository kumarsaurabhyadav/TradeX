package com.tradex.exchange.wallet.dto;

import java.math.BigDecimal;

public record WalletSettlementResponse(

    Long buyerWalletId,

    Long sellerWalletId,

    BigDecimal reservedAmount,

    BigDecimal tradeValue,

    BigDecimal refundAmount,

    BigDecimal buyerAvailableBalance,

    BigDecimal buyerLockedBalance,

    BigDecimal sellerAvailableBalance

) {
}