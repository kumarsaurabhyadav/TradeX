package com.tradex.exchange.papertrading.service;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.tradex.exchange.papertrading.model.PaperOrder;

class PaperLimitExecutionIntegrationTest
    extends PaperTradingTestSupport {

    @Autowired
    private PaperLimitExecutionProcessor processor;

    @Autowired
    private PaperLimitOrderScanner scanner;

    @MockitoBean
    private PaperBatchQuoteService batchQuoteService;


    @Test
    void shouldDiscoverInstrumentWithOpenOrders() {

        limitBuy(10L, "1100.00");

        assertTrue(

            scanner.findActiveInstruments()
                .stream()
                .anyMatch(stock ->
                    stockId.equals(stock.getId())
                )
        );
    }


    @Test
    void shouldAutomaticallyExecuteEligibleBuyOrder() {

        PaperOrder order = limitBuy(10L, "1100.00");

        when(batchQuoteService.getQuotes(anyList()))
            .thenReturn(
                Map.of(
                    stockId,
                    quote("1000.00")
                )
            );

        processor.processOpenOrders();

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
    void shouldKeepIneligibleBuyOrderOpen() {

        PaperOrder order = limitBuy(10L, "1100.00");

        when(batchQuoteService.getQuotes(anyList()))
            .thenReturn(
                Map.of(
                    stockId,
                    quote("1200.00")
                )
            );

        processor.processOpenOrders();

        assertEquals(
            "OPEN",
            orderStatus(order.getId())
        );

        assertMoney("989000.00", availableBalance());

        assertMoney("11000.00", lockedBalance());

        assertEquals(0L, tradeCount());
    }


    @Test
    void shouldAutomaticallyExecuteEligibleSellOrder() {

        marketBuy(20L, "1000.00");

        PaperOrder order = limitSell(10L, "1200.00");

        when(batchQuoteService.getQuotes(anyList()))
            .thenReturn(
                Map.of(
                    stockId,
                    quote("1250.00")
                )
            );

        processor.processOpenOrders();

        assertEquals(
            "FILLED",
            orderStatus(order.getId())
        );

        assertMoney("992500.00", availableBalance());

        assertMoney(
            "2500.00",
            realizedPnl(order.getId())
        );

        assertEquals(10L, availableShares());

        assertEquals(0L, lockedShares());
    }


    @Test
    void shouldKeepIneligibleSellOrderOpen() {

        marketBuy(20L, "1000.00");

        PaperOrder order = limitSell(10L, "1200.00");

        when(batchQuoteService.getQuotes(anyList()))
            .thenReturn(
                Map.of(
                    stockId,
                    quote("1100.00")
                )
            );

        processor.processOpenOrders();

        assertEquals(
            "OPEN",
            orderStatus(order.getId())
        );

        assertEquals(10L, availableShares());

        assertEquals(10L, lockedShares());

        assertEquals(1L, tradeCount());
    }


    @Test
    void shouldSkipWhenQuoteUnavailable() {

        PaperOrder order = limitBuy(10L, "1100.00");

        when(batchQuoteService.getQuotes(anyList()))
            .thenReturn(Map.of());

        processor.processOpenOrders();

        assertEquals(
            "OPEN",
            orderStatus(order.getId())
        );

        assertEquals(0L, tradeCount());
    }


    @Test
    void shouldSkipExecutionWhenMarketClosed() {

        PaperOrder order = limitBuy(10L, "1100.00");

        when(marketSessionService.isMarketOpen())
            .thenReturn(false);

        processor.processOpenOrders();

        assertEquals(
            "OPEN",
            orderStatus(order.getId())
        );

        assertEquals(0L, tradeCount());

        verifyNoInteractions(batchQuoteService);
    }


    @Test
    void shouldNotExecuteSameOrderTwice() {

        PaperOrder order = limitBuy(10L, "1100.00");

        when(batchQuoteService.getQuotes(anyList()))
            .thenReturn(
                Map.of(
                    stockId,
                    quote("1000.00")
                )
            );

        processor.processOpenOrders();

        processor.processOpenOrders();

        assertEquals(
            "FILLED",
            orderStatus(order.getId())
        );

        assertEquals(1L, tradeCount());

        assertEquals(10L, availableShares());

        assertMoney("990000.00", availableBalance());
    }


    @Test
    void shouldExecuteMultipleEligibleOrders() {

        PaperOrder first = limitBuy(10L, "1100.00");

        PaperOrder second = limitBuy(5L, "1050.00");

        when(batchQuoteService.getQuotes(anyList()))
            .thenReturn(
                Map.of(
                    stockId,
                    quote("1000.00")
                )
            );

        processor.processOpenOrders();

        assertEquals(
            "FILLED",
            orderStatus(first.getId())
        );

        assertEquals(
            "FILLED",
            orderStatus(second.getId())
        );

        assertEquals(2L, tradeCount());

        assertEquals(15L, availableShares());

        assertMoney("985000.00", availableBalance());

        assertMoney("0.00", lockedBalance());
    }
}