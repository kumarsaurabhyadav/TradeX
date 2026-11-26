package com.tradex.exchange.wallet.service;

import com.tradex.exchange.ledger.service.LedgerService;
import com.tradex.exchange.wallet.dto.WalletSettlementResponse;
import com.tradex.exchange.wallet.model.Wallet;
import com.tradex.exchange.wallet.repository.WalletRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WalletSettlementTest {

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private LedgerService ledgerService;

    private WalletService walletService;

    private Wallet buyerWallet;

    private Wallet sellerWallet;

    private static final Long BUYER_ID = 10L;

    private static final Long SELLER_ID = 20L;

    private static final Long BUYER_WALLET_ID = 101L;

    private static final Long SELLER_WALLET_ID = 102L;


    // ==============================
    // TEST SETUP
    // ==============================

    @BeforeEach
    void setUp() {

        walletService = new WalletService(
            walletRepository,
            ledgerService,
            new BigDecimal("1000000.00")
        );

        buyerWallet = createWallet(
            BUYER_WALLET_ID,
            BUYER_ID,
            "965000.00",
            "35000.00"
        );

        sellerWallet = createWallet(
            SELLER_WALLET_ID,
            SELLER_ID,
            "1000000.00",
            "0.00"
        );
    }


    // ==============================
    // TEST 1: FULL SETTLEMENT
    // ==============================

    @Test
    void shouldSettleFullTrade() {

        mockWallets();

        WalletSettlementResponse result =
            walletService.settleTrade(
                BUYER_ID,
                SELLER_ID,
                money("3500"),
                money("3500"),
                10,
                "TEST-1"
            );

        assertMoney("35000", result.tradeValue());

        assertMoney("0", buyerWallet.getLockedBalance());

        assertMoney(
            "965000",
            buyerWallet.getAvailableBalance()
        );

        assertMoney(
            "1035000",
            sellerWallet.getAvailableBalance()
        );

        verify(ledgerService).recordTradeSettlement(
            BUYER_WALLET_ID,
            SELLER_WALLET_ID,
            money("35000"),
            "TRADE_SETTLEMENT:TEST-1"
        );
    }


    // ==============================
    // TEST 2: PARTIAL SETTLEMENT
    // ==============================

    @Test
    void shouldSettlePartialTrade() {

        mockWallets();

        WalletSettlementResponse result =
            walletService.settleTrade(
                BUYER_ID,
                SELLER_ID,
                money("3500"),
                money("3500"),
                4,
                "TEST-2"
            );

        assertMoney("14000", result.tradeValue());

        assertMoney(
            "21000",
            buyerWallet.getLockedBalance()
        );

        assertMoney(
            "1014000",
            sellerWallet.getAvailableBalance()
        );
    }


    // ==============================
    // TEST 3: PRICE IMPROVEMENT
    // ==============================

    @Test
    void shouldRefundPriceImprovement() {

        mockWallets();

        WalletSettlementResponse result =
            walletService.settleTrade(
                BUYER_ID,
                SELLER_ID,
                money("3500"),
                money("3480"),
                10,
                "TEST-3"
            );

        assertMoney("35000", result.reservedAmount());

        assertMoney("34800", result.tradeValue());

        assertMoney("200", result.refundAmount());

        assertMoney(
            "965200",
            buyerWallet.getAvailableBalance()
        );

        assertMoney(
            "0",
            buyerWallet.getLockedBalance()
        );

        assertMoney(
            "1034800",
            sellerWallet.getAvailableBalance()
        );

        verify(ledgerService).recordTradeSettlement(
            BUYER_WALLET_ID,
            SELLER_WALLET_ID,
            money("34800"),
            "TRADE_SETTLEMENT:TEST-3"
        );

        verify(ledgerService).recordFundRelease(
            BUYER_WALLET_ID,
            money("200"),
            "TRADE_REFUND:TEST-3"
        );
    }


    // ==============================
    // TEST 4: NO REFUND
    // ==============================

    @Test
    void shouldNotRecordRefundWhenPricesAreEqual() {

        mockWallets();

        WalletSettlementResponse result =
            walletService.settleTrade(
                BUYER_ID,
                SELLER_ID,
                money("3500"),
                money("3500"),
                10,
                "TEST-4"
            );

        assertMoney("0", result.refundAmount());

        verify(ledgerService, never())
            .recordFundRelease(
                anyLong(),
                any(BigDecimal.class),
                anyString()
            );
    }


    // ==============================
    // TEST 5: INSUFFICIENT FUNDS
    // ==============================

    @Test
    void shouldRejectInsufficientLockedFunds() {

        buyerWallet.setLockedBalance(
            money("1000")
        );

        mockWallets();

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> walletService.settleTrade(
                    BUYER_ID,
                    SELLER_ID,
                    money("3500"),
                    money("3500"),
                    10,
                    "TEST-5"
                )
            );

        assertEquals(
            HttpStatus.CONFLICT,
            exception.getStatusCode()
        );

        assertMoney(
            "1000",
            buyerWallet.getLockedBalance()
        );

        assertMoney(
            "1000000",
            sellerWallet.getAvailableBalance()
        );

        verify(walletRepository, never())
            .saveAndFlush(any(Wallet.class));

        verifyNoInteractions(ledgerService);
    }


    // ==============================
    // TEST 6: SELF-TRADING
    // ==============================

    @Test
    void shouldRejectSelfTrading() {

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> walletService.settleTrade(
                    BUYER_ID,
                    BUYER_ID,
                    money("3500"),
                    money("3500"),
                    10,
                    "TEST-6"
                )
            );

        assertEquals(
            HttpStatus.CONFLICT,
            exception.getStatusCode()
        );

        verifyNoInteractions(
            walletRepository,
            ledgerService
        );
    }


    // ==============================
    // TEST 7: ZERO QUANTITY
    // ==============================

    @Test
    void shouldRejectZeroQuantity() {

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> walletService.settleTrade(
                    BUYER_ID,
                    SELLER_ID,
                    money("3500"),
                    money("3500"),
                    0,
                    "TEST-7"
                )
            );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.getStatusCode()
        );

        verifyNoInteractions(
            walletRepository,
            ledgerService
        );
    }


    // ==============================
    // TEST 8: NEGATIVE QUANTITY
    // ==============================

    @Test
    void shouldRejectNegativeQuantity() {

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> walletService.settleTrade(
                    BUYER_ID,
                    SELLER_ID,
                    money("3500"),
                    money("3500"),
                    -10,
                    "TEST-8"
                )
            );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.getStatusCode()
        );

        verifyNoInteractions(
            walletRepository,
            ledgerService
        );
    }


    // ==============================
    // TEST 9: INVALID EXECUTION PRICE
    // ==============================

    @Test
    void shouldRejectPriceAboveBuyLimit() {

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> walletService.settleTrade(
                    BUYER_ID,
                    SELLER_ID,
                    money("3500"),
                    money("3600"),
                    10,
                    "TEST-9"
                )
            );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.getStatusCode()
        );

        verifyNoInteractions(
            walletRepository,
            ledgerService
        );
    }


    // ==============================
    // TEST 10: INVALID REFERENCE
    // ==============================

    @Test
    void shouldRejectInvalidReference() {

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> walletService.settleTrade(
                    BUYER_ID,
                    SELLER_ID,
                    money("3500"),
                    money("3500"),
                    10,
                    ""
                )
            );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.getStatusCode()
        );

        verifyNoInteractions(
            walletRepository,
            ledgerService
        );
    }


    // ==============================
    // TEST 11: DETERMINISTIC LOCKING
    // ==============================

    @Test
    void shouldLockWalletsInAscendingUserIdOrder() {

        Wallet highIdBuyer = createWallet(
            102L,
            20L,
            "965000.00",
            "35000.00"
        );

        Wallet lowIdSeller = createWallet(
            101L,
            10L,
            "1000000.00",
            "0.00"
        );

        when(walletRepository.findByUserIdForUpdate(10L))
            .thenReturn(Optional.of(lowIdSeller));

        when(walletRepository.findByUserIdForUpdate(20L))
            .thenReturn(Optional.of(highIdBuyer));

        walletService.settleTrade(
            20L,
            10L,
            money("3500"),
            money("3500"),
            10,
            "TEST-11"
        );

        InOrder inOrder = inOrder(walletRepository);

        inOrder.verify(walletRepository)
            .findByUserIdForUpdate(10L);

        inOrder.verify(walletRepository)
            .findByUserIdForUpdate(20L);

        assertMoney(
            "0",
            highIdBuyer.getLockedBalance()
        );

        assertMoney(
            "1035000",
            lowIdSeller.getAvailableBalance()
        );
    }


    // ==============================
    // TEST 12: MONEY CONSERVATION
    // ==============================

    @Test
    void shouldPreserveTotalSystemFunds() {

        mockWallets();

        BigDecimal totalBefore =
            totalWalletBalance(buyerWallet)
                .add(totalWalletBalance(sellerWallet));

        walletService.settleTrade(
            BUYER_ID,
            SELLER_ID,
            money("3500"),
            money("3480"),
            10,
            "TEST-12"
        );

        BigDecimal totalAfter =
            totalWalletBalance(buyerWallet)
                .add(totalWalletBalance(sellerWallet));

        assertEquals(
            0,
            totalBefore.compareTo(totalAfter)
        );

        assertMoney("2000000", totalAfter);
    }


    // ==============================
    // HELPER METHODS
    // ==============================

    private void mockWallets() {

        when(walletRepository.findByUserIdForUpdate(BUYER_ID))
            .thenReturn(Optional.of(buyerWallet));

        when(walletRepository.findByUserIdForUpdate(SELLER_ID))
            .thenReturn(Optional.of(sellerWallet));
    }


    private Wallet createWallet(
        Long walletId,
        Long userId,
        String availableBalance,
        String lockedBalance
    ) {

        Wallet wallet = new Wallet();

        wallet.setId(walletId);

        wallet.setUserId(userId);

        wallet.setAvailableBalance(
            money(availableBalance)
        );

        wallet.setLockedBalance(
            money(lockedBalance)
        );

        return wallet;
    }


    private BigDecimal money(String amount) {

        return new BigDecimal(amount).setScale(2);
    }


    private void assertMoney(
        String expected,
        BigDecimal actual
    ) {

        assertNotNull(actual);

        assertEquals(
            0,
            money(expected).compareTo(actual),
            "Expected: " + expected +
            ", Actual: " + actual
        );
    }


    private BigDecimal totalWalletBalance(
        Wallet wallet
    ) {

        return wallet.getAvailableBalance()
            .add(wallet.getLockedBalance());
    }
}