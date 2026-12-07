package com.tradex.exchange.trade.service;

import com.tradex.exchange.matching.model.MatchResult;

import com.tradex.exchange.order.model.Order;
import com.tradex.exchange.order.model.OrderSide;
import com.tradex.exchange.order.model.OrderStatus;

import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.model.StockStatus;

import com.tradex.exchange.trade.model.Trade;
import com.tradex.exchange.trade.dto.TradeExecutionResponse;

import org.junit.jupiter.api.Test;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class TradeExecutionIntegrationTest
        extends TradeExecutionTestSupport {


    // TEST 1: FULL EXECUTION

    @Test
    void shouldExecuteFullTradeAtomically() {

        Order buy = createBuyOrder(10, "3500");

        Order sell = createSellOrder(10, "3500");

        TradeExecutionResponse response =
            tradeExecutionService.executeTrade(
                match(buy, sell, 10, "3500")
            );

        assertNotNull(response.tradeId());

        assertEquals(
            10L,
            response.executionQuantity()
        );

        assertMoney(
            "35000",
            response.tradeValue()
        );

        assertOrder(
            buy.getId(),
            10,
            0,
            OrderStatus.FILLED
        );

        assertOrder(
            sell.getId(),
            10,
            0,
            OrderStatus.FILLED
        );

        assertWallet(buyerId, "965000", "0");

        assertWallet(sellerId, "1035000", "0");

        assertHolding(buyerId, 10, 0);

        assertHolding(sellerId, 90, 0);

        assertEquals(1L, tradeCount());

        assertBothWalletsReconciled();
    }


    // TEST 2: PARTIAL BUY EXECUTION

    @Test
    void shouldPartiallyFillBuyOrder() {

        Order buy = createBuyOrder(20, "3500");

        Order sell = createSellOrder(10, "3500");

        tradeExecutionService.executeTrade(
            match(buy, sell, 10, "3500")
        );

        assertOrder(
            buy.getId(),
            10,
            10,
            OrderStatus.PARTIALLY_FILLED
        );

        assertOrder(
            sell.getId(),
            10,
            0,
            OrderStatus.FILLED
        );

        assertWallet(buyerId, "930000", "35000");

        assertWallet(sellerId, "1035000", "0");

        assertHolding(buyerId, 10, 0);

        assertBothWalletsReconciled();
    }


    // TEST 3: PARTIAL SELL EXECUTION

    @Test
    void shouldPartiallyFillSellOrder() {

        Order buy = createBuyOrder(10, "3500");

        Order sell = createSellOrder(20, "3500");

        tradeExecutionService.executeTrade(
            match(buy, sell, 10, "3500")
        );

        assertOrder(
            buy.getId(),
            10,
            0,
            OrderStatus.FILLED
        );

        assertOrder(
            sell.getId(),
            10,
            10,
            OrderStatus.PARTIALLY_FILLED
        );

        assertHolding(sellerId, 80, 10);

        assertHolding(buyerId, 10, 0);
    }


    // TEST 4: PRICE IMPROVEMENT

    @Test
    void shouldRefundPriceImprovement() {

        Order sell = createSellOrder(10, "3480");

        Order buy = createBuyOrder(10, "3500");

        TradeExecutionResponse response =
            tradeExecutionService.executeTrade(
                match(buy, sell, 10, "3480")
            );

        assertMoney(
            "200",
            response.refundAmount()
        );

        assertMoney(
            "34800",
            response.tradeValue()
        );

        assertWallet(buyerId, "965200", "0");

        assertWallet(sellerId, "1034800", "0");

        assertMoney(
            "3480",
            getHolding(buyerId).getAverageBuyPrice()
        );

        assertBothWalletsReconciled();
    }


    // TEST 5: TRADE PERSISTENCE

    @Test
    void shouldPersistCorrectTradeDetails() {

        Order buy = createBuyOrder(10, "3500");

        Order sell = createSellOrder(10, "3500");

        TradeExecutionResponse response =
            tradeExecutionService.executeTrade(
                match(buy, sell, 10, "3500")
            );

        Trade trade = tradeRepository
            .findById(response.tradeId())
            .orElseThrow();

        assertEquals(stockId, trade.getStockId());

        assertEquals(buyerId, trade.getBuyerId());

        assertEquals(sellerId, trade.getSellerId());

        assertEquals(
            buy.getId(),
            trade.getBuyOrderId()
        );

        assertEquals(
            sell.getId(),
            trade.getSellOrderId()
        );

        assertEquals(
            10L,
            trade.getQuantity().longValue()
        );

        assertMoney("3500", trade.getPrice());

        assertMoney("35000", trade.getTradeValue());

        assertNotNull(trade.getExecutedAt());
    }


    // TEST 6: STOCK MARKET UPDATE

    @Test
    void shouldUpdateStockPriceAndVolume() {

        Order buy = createBuyOrder(10, "3500");

        Order sell = createSellOrder(10, "3500");

        tradeExecutionService.executeTrade(
            match(buy, sell, 10, "3500")
        );

        Stock stock = getStock();

        assertMoney(
            "3500",
            stock.getCurrentPrice()
        );

        assertEquals(
            10L,
            stock.getTotalVolume()
        );

        assertMoney(
            "3400",
            stock.getPreviousClose()
        );
    }


    // TEST 7: DUPLICATE EXECUTION

    @Test
    void shouldRejectDuplicateExecution() {

        Order buy = createBuyOrder(10, "3500");

        Order sell = createSellOrder(10, "3500");

        MatchResult result =
            match(buy, sell, 10, "3500");

        tradeExecutionService.executeTrade(result);

        long ledgerBefore =
            ledgerTransactionCount();

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> tradeExecutionService
                    .executeTrade(result)
            );

        assertEquals(
            HttpStatus.CONFLICT,
            exception.getStatusCode()
        );

        assertEquals(1L, tradeCount());

        assertEquals(
            ledgerBefore,
            ledgerTransactionCount()
        );

        assertWallet(buyerId, "965000", "0");

        assertWallet(sellerId, "1035000", "0");

        assertHolding(buyerId, 10, 0);

        assertBothWalletsReconciled();
    }


    // TEST 8: NON-CROSSING PRICES

    @Test
    void shouldRejectNonCrossingOrders() {

        Order buy = createBuyOrder(10, "3400");

        Order sell = createSellOrder(10, "3500");

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> tradeExecutionService.executeTrade(
                    match(buy, sell, 10, "3500")
                )
            );

        assertEquals(
            HttpStatus.CONFLICT,
            exception.getStatusCode()
        );

        assertEquals(0L, tradeCount());

        assertOrder(
            buy.getId(),
            0,
            10,
            OrderStatus.OPEN
        );

        assertWallet(buyerId, "966000", "34000");

        assertHolding(sellerId, 90, 10);
    }


    // TEST 9: INVALID QUANTITY

    @Test
    void shouldRejectIncorrectExecutionQuantity() {

        Order buy = createBuyOrder(10, "3500");

        Order sell = createSellOrder(10, "3500");

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> tradeExecutionService.executeTrade(
                    match(buy, sell, 11, "3500")
                )
            );

        assertEquals(
            HttpStatus.CONFLICT,
            exception.getStatusCode()
        );

        assertEquals(0L, tradeCount());

        assertWallet(buyerId, "965000", "35000");

        assertHolding(sellerId, 90, 10);
    }


    // TEST 10: PORTFOLIO FAILURE ROLLBACK

    @Test
    void shouldRollbackWalletAndLedgerWhenSharesFail() {

        Order buy = createBuyOrder(10, "3500");

        // Intentionally create an order without
        // reserving seller shares.

        Order sell = createOrder(
            sellerId,
            OrderSide.SELL,
            10,
            "3500"
        );

        long ledgerBefore =
            ledgerTransactionCount();

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> tradeExecutionService.executeTrade(
                    match(buy, sell, 10, "3500")
                )
            );

        assertEquals(
            HttpStatus.CONFLICT,
            exception.getStatusCode()
        );

        assertEquals(
            "Insufficient locked shares",
            exception.getReason()
        );

        assertEquals(0L, tradeCount());

        assertEquals(
            ledgerBefore,
            ledgerTransactionCount()
        );

        assertWallet(buyerId, "965000", "35000");

        assertWallet(sellerId, "1000000", "0");

        assertHolding(sellerId, 100, 0);

        assertTrue(
            holdingRepository
                .findByUserIdAndStockId(
                    buyerId,
                    stockId
                )
                .isEmpty()
        );

        assertOrder(
            buy.getId(),
            0,
            10,
            OrderStatus.OPEN
        );

        assertOrder(
            sell.getId(),
            0,
            10,
            OrderStatus.OPEN
        );

        assertMoney(
            "3450",
            getStock().getCurrentPrice()
        );

        assertEquals(
            0L,
            getStock().getTotalVolume()
        );

        assertBothWalletsReconciled();
    }


    // TEST 11: WALLET FAILURE ROLLBACK

    @Test
    void shouldRollbackTradeWhenFundsAreInsufficient() {

        // Intentionally create a buy order
        // without reserving funds.

        Order buy = createOrder(
            buyerId,
            OrderSide.BUY,
            10,
            "3500"
        );

        Order sell = createSellOrder(10, "3500");

        long ledgerBefore =
            ledgerTransactionCount();

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> tradeExecutionService.executeTrade(
                    match(buy, sell, 10, "3500")
                )
            );

        assertEquals(
            HttpStatus.CONFLICT,
            exception.getStatusCode()
        );

        assertEquals(0L, tradeCount());

        assertEquals(
            ledgerBefore,
            ledgerTransactionCount()
        );

        assertWallet(buyerId, "1000000", "0");

        assertWallet(sellerId, "1000000", "0");

        assertHolding(sellerId, 90, 10);

        assertOrder(
            buy.getId(),
            0,
            10,
            OrderStatus.OPEN
        );

        assertBothWalletsReconciled();
    }


    // TEST 12: INACTIVE STOCK

    @Test
    void shouldRejectTradingForHaltedStock() {

        Order buy = createBuyOrder(10, "3500");

        Order sell = createSellOrder(10, "3500");

        Stock stock = getStock();

        stock.setStatus(StockStatus.HALTED);

        stockRepository.saveAndFlush(stock);

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> tradeExecutionService.executeTrade(
                    match(buy, sell, 10, "3500")
                )
            );

        assertEquals(
            HttpStatus.CONFLICT,
            exception.getStatusCode()
        );

        assertEquals(0L, tradeCount());

        assertWallet(buyerId, "965000", "35000");

        assertHolding(sellerId, 90, 10);
    }
}