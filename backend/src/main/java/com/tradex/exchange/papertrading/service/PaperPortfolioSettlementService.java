package com.tradex.exchange.papertrading.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.portfolio.model.Holding;
import com.tradex.exchange.portfolio.repository.HoldingRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class PaperPortfolioSettlementService {

    private final HoldingRepository holdingRepository;

    private final PaperWalletSettlementService walletService;

    private final PaperOrderValidationService validationService;


    // ==========================================
    // CREDIT PURCHASED SHARES
    // ==========================================

    public void creditPurchasedShares(
        Long userId,
        Long stockId,
        long quantity,
        BigDecimal executionPrice
    ) {

        validationService.validateQuantity(quantity);

        executionPrice =
            validationService.validatePrice(executionPrice);

        // Serialize holding creation for the same user.
        walletService.lockWallet(userId);

        Holding holding = holdingRepository
            .findForUpdate(userId, stockId)
            .orElseGet(() ->
                createHolding(userId, stockId)
            );

        long existingQuantity =
            holding.getTotalQuantity();

        long updatedTotalQuantity =
            Math.addExact(existingQuantity, quantity);

        BigDecimal existingInvestedValue =
            holding.getAverageBuyPrice().multiply(
                BigDecimal.valueOf(existingQuantity)
            );

        BigDecimal purchasedValue =
            executionPrice.multiply(
                BigDecimal.valueOf(quantity)
            );

        BigDecimal updatedInvestedValue =
            existingInvestedValue.add(purchasedValue);

        BigDecimal updatedAveragePrice =
            updatedInvestedValue.divide(
                BigDecimal.valueOf(updatedTotalQuantity),
                4,
                RoundingMode.HALF_UP
            );

        if (updatedAveragePrice.precision() > 19) {

            throw conflict(
                "Average buy price exceeds supported limit"
            );
        }

        holding.setAvailableQuantity(
            Math.addExact(
                holding.getAvailableQuantity(),
                quantity
            )
        );

        holding.setAverageBuyPrice(
            updatedAveragePrice
        );

        holdingRepository.saveAndFlush(holding);
    }


    // ==========================================
    // RESERVE SHARES FOR LIMIT SELL
    // ==========================================

    public void reserveSellShares(
        Long userId,
        Long stockId,
        long quantity
    ) {

        validationService.validateQuantity(quantity);

        walletService.lockWallet(userId);

        Holding holding =
            getHoldingForUpdate(userId, stockId);

        if (holding.getAvailableQuantity() < quantity) {

            throw conflict(
                "Insufficient available shares"
            );
        }

        holding.setAvailableQuantity(
            holding.getAvailableQuantity() - quantity
        );

        holding.setLockedQuantity(
            Math.addExact(
                holding.getLockedQuantity(),
                quantity
            )
        );

        holdingRepository.saveAndFlush(holding);
    }


    // ==========================================
    // MARKET SELL
    // ==========================================

    public BigDecimal settleMarketSell(
        Long userId,
        Long stockId,
        long quantity,
        BigDecimal executionPrice
    ) {

        validationService.validateQuantity(quantity);

        executionPrice =
            validationService.validatePrice(executionPrice);

        walletService.lockWallet(userId);

        Holding holding =
            getHoldingForUpdate(userId, stockId);

        if (holding.getAvailableQuantity() < quantity) {

            throw conflict(
                "Insufficient available shares"
            );
        }

        BigDecimal realizedPnl =
            calculateRealizedPnl(
                holding,
                quantity,
                executionPrice
            );

        holding.setAvailableQuantity(
            holding.getAvailableQuantity() - quantity
        );

        resetAveragePriceIfEmpty(holding);

        holdingRepository.saveAndFlush(holding);

        return realizedPnl;
    }


    // ==========================================
    // LIMIT SELL
    // ==========================================

    public BigDecimal settleLimitSell(
        Long userId,
        Long stockId,
        long quantity,
        BigDecimal executionPrice
    ) {

        validationService.validateQuantity(quantity);

        executionPrice =
            validationService.validatePrice(executionPrice);

        walletService.lockWallet(userId);

        Holding holding =
            getHoldingForUpdate(userId, stockId);

        if (holding.getLockedQuantity() < quantity) {

            throw conflict(
                "Insufficient locked shares"
            );
        }

        BigDecimal realizedPnl =
            calculateRealizedPnl(
                holding,
                quantity,
                executionPrice
            );

        holding.setLockedQuantity(
            holding.getLockedQuantity() - quantity
        );

        resetAveragePriceIfEmpty(holding);

        holdingRepository.saveAndFlush(holding);

        return realizedPnl;
    }


    // ==========================================
    // RELEASE CANCELLED SELL SHARES
    // ==========================================

    public void releaseSellShares(
        Long userId,
        Long stockId,
        long quantity
    ) {

        validationService.validateQuantity(quantity);

        walletService.lockWallet(userId);

        Holding holding =
            getHoldingForUpdate(userId, stockId);

        if (holding.getLockedQuantity() < quantity) {

            throw conflict(
                "Insufficient locked shares"
            );
        }

        holding.setLockedQuantity(
            holding.getLockedQuantity() - quantity
        );

        holding.setAvailableQuantity(
            Math.addExact(
                holding.getAvailableQuantity(),
                quantity
            )
        );

        holdingRepository.saveAndFlush(holding);
    }


    // ==========================================
    // REALIZED PROFIT AND LOSS
    // ==========================================

    private BigDecimal calculateRealizedPnl(
        Holding holding,
        long quantity,
        BigDecimal executionPrice
    ) {

        BigDecimal realizedPnl =
            executionPrice
                .subtract(holding.getAverageBuyPrice())
                .multiply(BigDecimal.valueOf(quantity))
                .setScale(2, RoundingMode.HALF_UP);

        if (realizedPnl.precision() > 19) {

            throw conflict(
                "Realized P&L exceeds supported limit"
            );
        }

        return realizedPnl;
    }


    // ==========================================
    // HOLDING CREATION
    // ==========================================

    private Holding createHolding(
        Long userId,
        Long stockId
    ) {

        Holding holding = new Holding();

        holding.setUserId(userId);

        holding.setStockId(stockId);

        holding.setAvailableQuantity(0L);

        holding.setLockedQuantity(0L);

        holding.setAverageBuyPrice(
            BigDecimal.ZERO.setScale(4)
        );

        return holding;
    }


    private Holding getHoldingForUpdate(
        Long userId,
        Long stockId
    ) {

        return holdingRepository
            .findForUpdate(userId, stockId)
            .orElseThrow(() ->
                conflict("Holding not found")
            );
    }


    private void resetAveragePriceIfEmpty(
        Holding holding
    ) {

        if (holding.getTotalQuantity() == 0) {

            holding.setAverageBuyPrice(
                BigDecimal.ZERO.setScale(4)
            );
        }
    }


    private ResponseStatusException conflict(
        String message
    ) {

        return new ResponseStatusException(
            HttpStatus.CONFLICT,
            message
        );
    }
}