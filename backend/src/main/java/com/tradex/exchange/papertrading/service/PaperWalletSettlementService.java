package com.tradex.exchange.papertrading.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.ledger.service.LedgerService;
import com.tradex.exchange.wallet.model.Wallet;
import com.tradex.exchange.wallet.repository.WalletRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class PaperWalletSettlementService {

    private final WalletRepository walletRepository;

    private final LedgerService ledgerService;


    // ==========================================
    // LOCK USER WALLET
    // ==========================================

    public Wallet lockWallet(Long userId) {

        return walletRepository
            .findByUserIdForUpdate(userId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Wallet not found"
                )
            );
    }


    // ==========================================
    // RESERVE LIMIT BUY FUNDS
    // ==========================================

    public void reserveBuyFunds(
        Long userId,
        Long orderId,
        BigDecimal amount
    ) {

        validateOrderId(orderId);

        amount = validateAmount(amount);

        Wallet wallet = lockWallet(userId);

        requireAvailableFunds(wallet, amount);

        BigDecimal newLockedBalance =
            validateBalance(
                wallet.getLockedBalance().add(amount)
            );

        wallet.setAvailableBalance(
            wallet.getAvailableBalance().subtract(amount)
        );

        wallet.setLockedBalance(newLockedBalance);

        walletRepository.saveAndFlush(wallet);

        ledgerService.recordFundReservation(
            wallet.getId(),
            amount,
            "PAPER_RESERVATION:" + orderId
        );
    }


    // ==========================================
    // MARKET BUY SETTLEMENT
    // ==========================================

    public void settleMarketBuy(
        Long userId,
        Long orderId,
        BigDecimal tradeValue
    ) {

        validateOrderId(orderId);

        tradeValue = validateAmount(tradeValue);

        Wallet wallet = lockWallet(userId);

        requireAvailableFunds(wallet, tradeValue);

        wallet.setAvailableBalance(
            wallet.getAvailableBalance()
                .subtract(tradeValue)
        );

        walletRepository.saveAndFlush(wallet);

        ledgerService.recordPaperMarketBuySettlement(
            wallet.getId(),
            orderId,
            tradeValue
        );
    }


    // ==========================================
    // LIMIT BUY SETTLEMENT
    // ==========================================

    public void settleLimitBuy(
        Long userId,
        Long orderId,
        BigDecimal reservedAmount,
        BigDecimal tradeValue
    ) {

        validateOrderId(orderId);

        reservedAmount = validateAmount(reservedAmount);

        tradeValue = validateAmount(tradeValue);

        if (tradeValue.compareTo(reservedAmount) > 0) {

            throw conflict(
                "Trade value exceeds reserved funds"
            );
        }

        Wallet wallet = lockWallet(userId);

        requireLockedFunds(wallet, reservedAmount);

        BigDecimal refundAmount =
            reservedAmount.subtract(tradeValue);

        BigDecimal newAvailableBalance =
            validateBalance(
                wallet.getAvailableBalance()
                    .add(refundAmount)
            );

        wallet.setLockedBalance(
            wallet.getLockedBalance()
                .subtract(reservedAmount)
        );

        wallet.setAvailableBalance(
            newAvailableBalance
        );

        walletRepository.saveAndFlush(wallet);

        ledgerService.recordPaperLimitBuySettlement(
            wallet.getId(),
            orderId,
            tradeValue
        );

        if (refundAmount.signum() > 0) {

            ledgerService.recordFundRelease(
                wallet.getId(),
                refundAmount,
                "PAPER_REFUND:" + orderId
            );
        }
    }


    // ==========================================
    // SELL SETTLEMENT
    // ==========================================

    public void settleSell(
        Long userId,
        Long orderId,
        BigDecimal tradeValue
    ) {

        validateOrderId(orderId);

        tradeValue = validateAmount(tradeValue);

        Wallet wallet = lockWallet(userId);

        BigDecimal newBalance =
            validateBalance(
                wallet.getAvailableBalance()
                    .add(tradeValue)
            );

        wallet.setAvailableBalance(newBalance);

        walletRepository.saveAndFlush(wallet);

        ledgerService.recordPaperSellSettlement(
            wallet.getId(),
            orderId,
            tradeValue
        );
    }


    // ==========================================
    // CANCEL LIMIT BUY RESERVATION
    // ==========================================

    public void releaseBuyFunds(
        Long userId,
        Long orderId,
        BigDecimal reservedAmount
    ) {

        validateOrderId(orderId);

        reservedAmount = validateAmount(reservedAmount);

        Wallet wallet = lockWallet(userId);

        requireLockedFunds(wallet, reservedAmount);

        BigDecimal newAvailableBalance =
            validateBalance(
                wallet.getAvailableBalance()
                    .add(reservedAmount)
            );

        wallet.setLockedBalance(
            wallet.getLockedBalance()
                .subtract(reservedAmount)
        );

        wallet.setAvailableBalance(
            newAvailableBalance
        );

        walletRepository.saveAndFlush(wallet);

        ledgerService.recordFundRelease(
            wallet.getId(),
            reservedAmount,
            "PAPER_CANCELLATION:" + orderId
        );
    }


    // ==========================================
    // VALIDATION
    // ==========================================

    private void requireAvailableFunds(
        Wallet wallet,
        BigDecimal amount
    ) {

        if (wallet.getAvailableBalance()
                .compareTo(amount) < 0) {

            throw conflict(
                "Insufficient available balance"
            );
        }
    }


    private void requireLockedFunds(
        Wallet wallet,
        BigDecimal amount
    ) {

        if (wallet.getLockedBalance()
                .compareTo(amount) < 0) {

            throw conflict(
                "Insufficient locked balance"
            );
        }
    }


    private void validateOrderId(Long orderId) {

        if (orderId == null || orderId <= 0) {

            throw new IllegalArgumentException(
                "Valid paper order ID is required"
            );
        }
    }


    private BigDecimal validateAmount(
        BigDecimal amount
    ) {

        if (amount == null || amount.signum() <= 0) {

            throw new IllegalArgumentException(
                "Amount must be greater than zero"
            );
        }

        return validateBalance(amount);
    }


    private BigDecimal validateBalance(
        BigDecimal amount
    ) {

        if (amount == null || amount.signum() < 0) {

            throw conflict(
                "Invalid wallet balance"
            );
        }

        BigDecimal normalized = amount.setScale(
            2,
            RoundingMode.UNNECESSARY
        );

        if (normalized.precision() > 19) {

            throw conflict(
                "Wallet balance exceeds supported limit"
            );
        }

        return normalized;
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