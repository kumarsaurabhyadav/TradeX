package com.tradex.exchange.portfolio.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;

import com.tradex.exchange.portfolio.model.Holding;
import com.tradex.exchange.stock.model.Stock;

public record HoldingResponse(

    Long holdingId,

    Long stockId,

    String symbol,

    String companyName,

    long availableQuantity,

    long lockedQuantity,

    long totalQuantity,

    BigDecimal averageBuyPrice,

    BigDecimal currentPrice,

    BigDecimal investedValue,

    BigDecimal currentValue,

    BigDecimal unrealizedProfitLoss,

    BigDecimal returnPercentage

) {

    public static HoldingResponse from(
        Holding holding,
        Stock stock
    ) {

        BigDecimal investedValue =
            holding.getInvestedValue()
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal currentValue =
            stock.getCurrentPrice()
                .multiply(
                    BigDecimal.valueOf(
                        holding.getTotalQuantity()
                    )
                )
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal profitLoss =
            currentValue.subtract(investedValue);

        BigDecimal returnPercentage =
            BigDecimal.ZERO.setScale(2);

        if (investedValue.signum() > 0) {

            returnPercentage = profitLoss
                .multiply(BigDecimal.valueOf(100))
                .divide(
                    investedValue,
                    2,
                    RoundingMode.HALF_UP
                );
        }

        return new HoldingResponse(

            holding.getId(),

            stock.getId(),

            stock.getSymbol(),

            stock.getCompanyName(),

            holding.getAvailableQuantity(),

            holding.getLockedQuantity(),

            holding.getTotalQuantity(),

            holding.getAverageBuyPrice(),

            stock.getCurrentPrice(),

            investedValue,

            currentValue,

            profitLoss,

            returnPercentage
        );
    }
}