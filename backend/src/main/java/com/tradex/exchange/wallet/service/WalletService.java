package com.tradex.exchange.wallet.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.wallet.dto.WalletResponse;
import com.tradex.exchange.wallet.model.Wallet;
import com.tradex.exchange.wallet.repository.WalletRepository;
import com.tradex.exchange.ledger.service.LedgerService;
import com.tradex.exchange.wallet.dto.WalletSettlementResponse;

@Service
@Transactional(readOnly = true)
public class WalletService {

    private final WalletRepository walletRepository;

    private final BigDecimal initialBalance;

    private final LedgerService ledgerService;

    public WalletService(

    WalletRepository walletRepository,

    LedgerService ledgerService,

    @Value("${tradex.wallet.initial-balance}")
    BigDecimal initialBalance

    ) {

    this.walletRepository = walletRepository;

    this.ledgerService = ledgerService;

    this.initialBalance = validateAmount(initialBalance);
    }

    // Create wallet during user registration
    @Transactional
public WalletResponse createWallet(Long userId) {

    if (walletRepository.existsByUserId(userId)) {

        throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Wallet already exists"
        );
    }

    Wallet wallet = new Wallet();

    wallet.setUserId(userId);

    wallet.setAvailableBalance(initialBalance);

    wallet.setLockedBalance(BigDecimal.ZERO);

    wallet.setCurrency("INR");

    Wallet savedWallet =
        walletRepository.saveAndFlush(wallet);

    // Record initial funding in financial ledger
    ledgerService.recordInitialFunding(

        savedWallet.getId(),

        initialBalance
    );

    return WalletResponse.from(savedWallet);
}


    // Get wallet details
    public WalletResponse getWallet(Long userId) {

        Wallet wallet = walletRepository
                .findByUserId(userId)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Wallet not found"
                    )
                );

        return WalletResponse.from(wallet);
    }


    // ==============================
// SETTLE TRADE FUNDS
// ==============================

@Transactional
public WalletSettlementResponse settleTrade(

    Long buyerId,

    Long sellerId,

    BigDecimal buyLimitPrice,

    BigDecimal executionPrice,

    long executionQuantity,

    String referenceId

) {

    // Validate users

    if (buyerId == null || sellerId == null) {

        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Buyer and seller are required"
        );
    }

    // Prevent self-trading

    if (buyerId.equals(sellerId)) {

        throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Self-trading is not allowed"
        );
    }

    // Validate quantity

    if (executionQuantity <= 0) {

        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Execution quantity must be positive"
        );
    }

    // Validate settlement reference

    if (referenceId == null ||
        referenceId.isBlank() ||
        referenceId.length() > 120) {

        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Invalid settlement reference"
        );
    }

    // Validate monetary precision

    buyLimitPrice = validateAmount(buyLimitPrice);

    executionPrice = validateAmount(executionPrice);

    if (executionPrice.compareTo(buyLimitPrice) > 0) {

        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Execution price exceeds buy limit price"
        );
    }

    BigDecimal quantity =
        BigDecimal.valueOf(executionQuantity);

    // Calculate financial amounts

    BigDecimal reservedAmount = validateAmount(
        buyLimitPrice.multiply(quantity)
    );

    BigDecimal tradeValue = validateAmount(
        executionPrice.multiply(quantity)
    );

    BigDecimal refundAmount =
        reservedAmount.subtract(tradeValue);


    // ==============================
    // LOCK WALLETS IN FIXED ORDER
    // ==============================

    Long firstUserId =
        Math.min(buyerId, sellerId);

    Long secondUserId =
        Math.max(buyerId, sellerId);

    Wallet firstWallet =
        getWalletForUpdate(firstUserId);

    Wallet secondWallet =
        getWalletForUpdate(secondUserId);

    Wallet buyerWallet =
        buyerId.equals(firstUserId)
            ? firstWallet
            : secondWallet;

    Wallet sellerWallet =
        sellerId.equals(firstUserId)
            ? firstWallet
            : secondWallet;


    // Validate locked funds

    if (buyerWallet.getLockedBalance()
            .compareTo(reservedAmount) < 0) {

        throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Insufficient locked funds for settlement"
        );
    }


    // Calculate updated balances

    BigDecimal buyerLockedBalance =
        buyerWallet.getLockedBalance()
            .subtract(reservedAmount);

    BigDecimal buyerAvailableBalance =
        buyerWallet.getAvailableBalance()
            .add(refundAmount);

    BigDecimal sellerAvailableBalance =
        sellerWallet.getAvailableBalance()
            .add(tradeValue);


    // Prevent database numeric overflow

    if (buyerAvailableBalance.precision() > 19 ||
        sellerAvailableBalance.precision() > 19) {

        throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Wallet balance exceeds supported limit"
        );
    }


    // ==============================
    // UPDATE BUYER WALLET
    // ==============================

    buyerWallet.setLockedBalance(
        buyerLockedBalance
    );

    buyerWallet.setAvailableBalance(
        buyerAvailableBalance
    );


    // ==============================
    // UPDATE SELLER WALLET
    // ==============================

    sellerWallet.setAvailableBalance(
        sellerAvailableBalance
    );


    // Persist updated wallets

    walletRepository.saveAndFlush(buyerWallet);

    walletRepository.saveAndFlush(sellerWallet);


    // ==============================
    // RECORD TRADE SETTLEMENT
    // ==============================

    ledgerService.recordTradeSettlement(

        buyerWallet.getId(),

        sellerWallet.getId(),

        tradeValue,

        "TRADE_SETTLEMENT:" + referenceId
    );


    // Record price improvement refund

    if (refundAmount.signum() > 0) {

        ledgerService.recordFundRelease(

            buyerWallet.getId(),

            refundAmount,

            "TRADE_REFUND:" + referenceId
        );
    }


    // Return settlement summary

    return new WalletSettlementResponse(

        buyerWallet.getId(),

        sellerWallet.getId(),

        reservedAmount,

        tradeValue,

        refundAmount,

        buyerWallet.getAvailableBalance(),

        buyerWallet.getLockedBalance(),

        sellerWallet.getAvailableBalance()
    );
}


    // Reserve funds when a buy order is placed
    @Transactional
    public WalletResponse reserveFunds(
        Long userId,
        BigDecimal amount
    ) {

        amount = validateAmount(amount);

        Wallet wallet = getWalletForUpdate(userId);

        if (wallet.getAvailableBalance()
                .compareTo(amount) < 0) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Insufficient available balance"
            );
        }

        wallet.setAvailableBalance(
            wallet.getAvailableBalance().subtract(amount)
        );

        wallet.setLockedBalance(
            wallet.getLockedBalance().add(amount)
        );

        return WalletResponse.from(
            walletRepository.saveAndFlush(wallet)
        );
    }

    // Release reserved funds when an order is cancelled
    @Transactional
    public WalletResponse releaseFunds(
        Long userId,
        BigDecimal amount
    ) {

        amount = validateAmount(amount);

        Wallet wallet = getWalletForUpdate(userId);

        if (wallet.getLockedBalance()
                .compareTo(amount) < 0) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Insufficient locked balance"
            );
        }

        wallet.setLockedBalance(
            wallet.getLockedBalance().subtract(amount)
        );

        wallet.setAvailableBalance(
            wallet.getAvailableBalance().add(amount)
        );

        return WalletResponse.from(
            walletRepository.saveAndFlush(wallet)
        );
    }

    // Deduct reserved funds after trade execution
    @Transactional
    public WalletResponse deductLockedFunds(
        Long userId,
        BigDecimal amount
    ) {

        amount = validateAmount(amount);

        Wallet wallet = getWalletForUpdate(userId);

        if (wallet.getLockedBalance()
                .compareTo(amount) < 0) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Insufficient locked balance"
            );
        }

        wallet.setLockedBalance(
            wallet.getLockedBalance().subtract(amount)
        );

        return WalletResponse.from(
            walletRepository.saveAndFlush(wallet)
        );
    }

    // Credit funds after selling stocks
    @Transactional
    public WalletResponse creditFunds(
        Long userId,
        BigDecimal amount
    ) {

        amount = validateAmount(amount);

        Wallet wallet = getWalletForUpdate(userId);

        wallet.setAvailableBalance(
            wallet.getAvailableBalance().add(amount)
        );

        return WalletResponse.from(
            walletRepository.saveAndFlush(wallet)
        );
    }

    // Lock wallet row before modifying balance
    private Wallet getWalletForUpdate(Long userId) {

        return walletRepository
                .findByUserIdForUpdate(userId)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Wallet not found"
                    )
                );
    }

    // Validate monetary amount
    private BigDecimal validateAmount(BigDecimal amount) {

        if (amount == null ||
                amount.compareTo(BigDecimal.ZERO) <= 0) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Amount must be greater than zero"
            );
        }

        try {

            BigDecimal normalizedAmount =
                amount.setScale(
                    2,
                    RoundingMode.UNNECESSARY
                );

            if (normalizedAmount.precision() > 19) {

                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Amount exceeds supported limit"
                );
            }

            return normalizedAmount;

        } catch (ArithmeticException exception) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Amount cannot have more than two decimal places"
            );
        }
    }
}