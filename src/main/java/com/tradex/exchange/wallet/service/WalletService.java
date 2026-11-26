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