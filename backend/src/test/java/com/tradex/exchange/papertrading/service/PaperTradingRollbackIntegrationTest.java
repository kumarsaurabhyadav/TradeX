package com.tradex.exchange.papertrading.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;

import com.tradex.exchange.papertrading.model.PaperOrder;

class PaperTradingRollbackIntegrationTest
    extends PaperTradingTestSupport {

    @MockitoSpyBean
    private PaperPortfolioSettlementService portfolioService;

    @MockitoSpyBean
    private PaperOrderLifecycleService lifecycleService;


    private PaperPortfolioSettlementService portfolioTarget() {

        return AopTestUtils.getUltimateTargetObject(
            portfolioService
        );
    }


    private PaperOrderLifecycleService lifecycleTarget() {

        return AopTestUtils.getUltimateTargetObject(
            lifecycleService
        );
    }


    @Test
    void shouldRollbackMarketBuyWhenPortfolioFails() {

        doThrow(
            new IllegalStateException(
                "Simulated portfolio failure"
            )
        ).when(portfolioTarget())
            .creditPurchasedShares(
                eq(userId),
                eq(stockId),
                eq(10L),
                any()
            );

        assertThrows(
            IllegalStateException.class,
            () -> marketBuy(10L, "1000.00")
        );

        assertMoney("1000000.00", availableBalance());

        assertMoney("0.00", lockedBalance());

        assertEquals(0L, availableShares());

        assertEquals(0L, tradeCount());

        assertEquals(0L, orderCount());

        assertEquals(0L, ledgerEntryCount());
    }


    @Test
    void shouldRollbackLimitExecutionWhenPortfolioFails() {

        PaperOrder order = limitBuy(10L, "1100.00");

        long initialLedgerEntries = ledgerEntryCount();

        doThrow(
            new IllegalStateException(
                "Simulated portfolio failure"
            )
        ).when(portfolioTarget())
            .creditPurchasedShares(
                eq(userId),
                eq(stockId),
                eq(10L),
                any()
            );

        assertThrows(
            IllegalStateException.class,
            () -> executionService.executeOrder(
                order.getId(),
                quote("1000.00")
            )
        );

        assertEquals(
            "OPEN",
            orderStatus(order.getId())
        );

        assertMoney("989000.00", availableBalance());

        assertMoney("11000.00", lockedBalance());

        assertEquals(0L, availableShares());

        assertEquals(0L, tradeCount());

        assertEquals(
            initialLedgerEntries,
            ledgerEntryCount()
        );
    }


    @Test
    void shouldRollbackCancellationWhenLifecycleFails() {

        PaperOrder order = limitBuy(10L, "1100.00");

        long initialLedgerEntries = ledgerEntryCount();

        doThrow(
            new IllegalStateException(
                "Simulated cancellation failure"
            )
        ).when(lifecycleTarget())
            .markCancelled(any(PaperOrder.class));

        assertThrows(
            IllegalStateException.class,
            () -> cancellationService.cancelOrder(
                userId,
                order.getId()
            )
        );

        assertEquals(
            "OPEN",
            orderStatus(order.getId())
        );

        assertMoney("989000.00", availableBalance());

        assertMoney("11000.00", lockedBalance());

        assertEquals(
            initialLedgerEntries,
            ledgerEntryCount()
        );
    }


    @Test
    void shouldRollbackTradeWhenFinalOrderUpdateFails() {

        doThrow(
            new IllegalStateException(
                "Simulated final order failure"
            )
        ).when(lifecycleTarget())
            .markFilled(
                any(PaperOrder.class),
                any()
            );

        assertThrows(
            IllegalStateException.class,
            () -> marketBuy(10L, "1000.00")
        );

        assertMoney("1000000.00", availableBalance());

        assertEquals(0L, availableShares());

        assertEquals(0L, tradeCount());

        assertEquals(0L, orderCount());

        assertEquals(0L, ledgerEntryCount());
    }


    private long ledgerEntryCount() {

        return jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM ledger_entries
            WHERE wallet_id = ?
            """,
            Long.class,
            walletId
        );
    }
}