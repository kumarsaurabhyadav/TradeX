package com.tradex.exchange.papertrading.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.papertrading.model.PaperOrder;

class PaperLimitOrderIntegrationTest
    extends PaperTradingTestSupport {


    @Test
    void shouldReserveLimitBuyFunds() {

        PaperOrder order = limitBuy(10L, "1100.00");

        assertEquals(
            "OPEN",
            orderStatus(order.getId())
        );

        assertMoney("989000.00", availableBalance());

        assertMoney("11000.00", lockedBalance());

        assertEquals(0L, tradeCount());
    }


    @Test
    void shouldExecuteLimitBuyAtBetterPrice() {

        PaperOrder order = limitBuy(10L, "1100.00");

        executionService.executeOrder(
            order.getId(),
            quote("1000.00")
        );

        assertEquals(
            "FILLED",
            orderStatus(order.getId())
        );

        assertMoney("990000.00", availableBalance());

        assertMoney("0.00", lockedBalance());

        assertEquals(10L, availableShares());

        assertEquals(1L, tradeCount());
    }


    @Test
    void shouldRejectLimitBuyAboveLimitPrice() {

        PaperOrder order = limitBuy(10L, "1100.00");

        assertThrows(
            ResponseStatusException.class,
            () -> executionService.executeOrder(
                order.getId(),
                quote("1200.00")
            )
        );

        assertEquals(
            "OPEN",
            orderStatus(order.getId())
        );

        assertMoney("989000.00", availableBalance());

        assertMoney("11000.00", lockedBalance());

        assertEquals(0L, tradeCount());
    }


    @Test
    void shouldReserveLimitSellShares() {

        marketBuy(20L, "1000.00");

        PaperOrder order = limitSell(10L, "1200.00");

        assertEquals(
            "OPEN",
            orderStatus(order.getId())
        );

        assertEquals(10L, availableShares());

        assertEquals(10L, lockedShares());

        assertMoney("980000.00", availableBalance());
    }


    @Test
    void shouldExecuteLimitSellAtBetterPrice() {

        marketBuy(20L, "1000.00");

        PaperOrder order = limitSell(10L, "1200.00");

        executionService.executeOrder(
            order.getId(),
            quote("1250.00")
        );

        assertEquals(
            "FILLED",
            orderStatus(order.getId())
        );

        assertEquals(10L, availableShares());

        assertEquals(0L, lockedShares());

        assertMoney("992500.00", availableBalance());

        assertMoney(
            "2500.00",
            realizedPnl(order.getId())
        );
    }


    @Test
    void shouldRejectLimitSellBelowLimitPrice() {

        marketBuy(20L, "1000.00");

        PaperOrder order = limitSell(10L, "1200.00");

        assertThrows(
            ResponseStatusException.class,
            () -> executionService.executeOrder(
                order.getId(),
                quote("1100.00")
            )
        );

        assertEquals(
            "OPEN",
            orderStatus(order.getId())
        );

        assertEquals(10L, availableShares());

        assertEquals(10L, lockedShares());

        assertEquals(1L, tradeCount());
    }


    @Test
    void shouldReleaseFundsAfterCancellation() {

        PaperOrder order = limitBuy(10L, "1100.00");

        cancellationService.cancelOrder(
            userId,
            order.getId()
        );

        assertEquals(
            "CANCELLED",
            orderStatus(order.getId())
        );

        assertMoney("1000000.00", availableBalance());

        assertMoney("0.00", lockedBalance());
    }


    @Test
    void shouldReleaseSharesAfterCancellation() {

        marketBuy(20L, "1000.00");

        PaperOrder order = limitSell(10L, "1200.00");

        cancellationService.cancelOrder(
            userId,
            order.getId()
        );

        assertEquals(
            "CANCELLED",
            orderStatus(order.getId())
        );

        assertEquals(20L, availableShares());

        assertEquals(0L, lockedShares());
    }


    @Test
    void shouldNotExecuteCancelledOrder() {

        PaperOrder order = limitBuy(10L, "1100.00");

        cancellationService.cancelOrder(
            userId,
            order.getId()
        );

        assertThrows(
            ResponseStatusException.class,
            () -> executionService.executeOrder(
                order.getId(),
                quote("1000.00")
            )
        );

        assertEquals(0L, tradeCount());

        assertMoney("1000000.00", availableBalance());
    }


    @Test
    void shouldNotReleaseFundsTwice() {

        PaperOrder order = limitBuy(10L, "1100.00");

        cancellationService.cancelOrder(
            userId,
            order.getId()
        );

        cancellationService.cancelOrder(
            userId,
            order.getId()
        );

        assertMoney("1000000.00", availableBalance());

        assertMoney("0.00", lockedBalance());
    }
}