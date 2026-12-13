package com.tradex.exchange.admin.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.admin.dto.AdminWalletReconciliationResponse;
import com.tradex.exchange.admin.dto.AdminWalletResponse;
import com.tradex.exchange.ledger.dto.LedgerResponse;
import com.tradex.exchange.ledger.model.AccountType;
import com.tradex.exchange.ledger.service.LedgerService;
import com.tradex.exchange.user.repository.UserRepository;
import com.tradex.exchange.wallet.model.Wallet;
import com.tradex.exchange.wallet.repository.WalletRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminWalletService {

    private final WalletRepository walletRepository;

    private final UserRepository userRepository;

    private final LedgerService ledgerService;


    // ==========================================
    // PLATFORM WALLET LISTING
    // ==========================================

    public Page<AdminWalletResponse> getWallets(

        Long userId,
        int page,
        int size

    ) {

        Pageable pageable = createPageable(
            page,
            size
        );

        if (userId != null && userId <= 0) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid user ID"
            );

        }

        Page<Wallet> wallets;

        if (userId != null) {

            var matchingWallet =
                walletRepository.findByUserId(userId);

            var content = matchingWallet.stream()
                .filter(wallet -> page == 0)
                .toList();

            wallets = new PageImpl<>(

                content,

                pageable,

                matchingWallet.isPresent() ? 1 : 0

            );

        } else {

            wallets = walletRepository.findAll(
                pageable
            );

        }

        Set<Long> userIds = wallets.getContent()

            .stream()

            .map(Wallet::getUserId)

            .collect(Collectors.toSet());

        Map<Long, String> emails =
            loadUserEmails(userIds);

        return wallets.map(wallet ->

            AdminWalletResponse.from(

                wallet,

                emails.get(wallet.getUserId())

            )

        );

    }


    // ==========================================
    // INDIVIDUAL WALLET DETAILS
    // ==========================================

    public AdminWalletResponse getWalletById(
        Long walletId
    ) {

        Wallet wallet = requireWallet(walletId);

        String email = userRepository

            .findById(wallet.getUserId())

            .map(user -> user.getEmail())

            .orElse(null);

        return AdminWalletResponse.from(
            wallet,
            email
        );

    }


    // ==========================================
    // WALLET LEDGER HISTORY
    // ==========================================

    public Page<LedgerResponse> getWalletHistory(

        Long walletId,
        int page,
        int size

    ) {

        Pageable pageable = createPageable(
            page,
            size
        );

        Wallet wallet = requireWallet(walletId);

        return ledgerService.getWalletHistory(

            wallet.getId(),

            pageable

        );

    }


    // ==========================================
    // WALLET RECONCILIATION
    // ==========================================

    @Transactional(
        readOnly = true,
        isolation = Isolation.REPEATABLE_READ
    )
    public AdminWalletReconciliationResponse reconcileWallet(
        Long walletId
    ) {

        Wallet wallet = requireWallet(walletId);

        BigDecimal ledgerAvailable =
            ledgerService.getAccountBalance(

                wallet.getId(),

                AccountType.AVAILABLE_FUNDS

            );

        BigDecimal ledgerLocked =
            ledgerService.getAccountBalance(

                wallet.getId(),

                AccountType.LOCKED_FUNDS

            );

        BigDecimal availableDifference =
            wallet.getAvailableBalance()
                .subtract(ledgerAvailable);

        BigDecimal lockedDifference =
            wallet.getLockedBalance()
                .subtract(ledgerLocked);

        boolean availableMatched =
            availableDifference.signum() == 0;

        boolean lockedMatched =
            lockedDifference.signum() == 0;

        return new AdminWalletReconciliationResponse(

            wallet.getId(),
            wallet.getUserId(),

            wallet.getAvailableBalance(),
            ledgerAvailable,
            availableDifference,

            wallet.getLockedBalance(),
            ledgerLocked,
            lockedDifference,

            availableMatched,
            lockedMatched,

            availableMatched && lockedMatched,

            Instant.now()

        );

    }


    // ==========================================
    // WALLET VALIDATION
    // ==========================================

    private Wallet requireWallet(Long walletId) {

        if (walletId == null || walletId <= 0) {

            throw new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "Invalid wallet ID"

            );

        }

        return walletRepository.findById(walletId)

            .orElseThrow(() ->

                new ResponseStatusException(

                    HttpStatus.NOT_FOUND,

                    "Wallet not found"

                )

            );

    }


    // ==========================================
    // BATCH USER EMAIL LOOKUP
    // ==========================================

    private Map<Long, String> loadUserEmails(
        Set<Long> userIds
    ) {

        Map<Long, String> emails =
            new HashMap<>();

        if (userIds.isEmpty()) {

            return emails;

        }

        userRepository.findAllById(userIds)

            .forEach(user ->

                emails.put(

                    user.getId(),

                    user.getEmail()

                )

            );

        return emails;

    }


    // ==========================================
    // PAGINATION
    // ==========================================

    private Pageable createPageable(

        int page,
        int size

    ) {

        if (

            page < 0 ||

            size < 1 ||

            size > 100 ||

            (long) page * size > Integer.MAX_VALUE

        ) {

            throw new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "Invalid pagination parameters"

            );

        }

        return PageRequest.of(

            page,

            size,

            Sort.by(

                Sort.Direction.DESC,

                "createdAt",

                "id"

            )

        );

    }

}