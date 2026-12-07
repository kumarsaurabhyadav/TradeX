package com.tradex.exchange.trade.service;

import com.tradex.exchange.matching.model.MatchResult;

import com.tradex.exchange.order.model.*;
import com.tradex.exchange.order.repository.OrderRepository;

import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.model.StockStatus;
import com.tradex.exchange.stock.repository.StockRepository;

import com.tradex.exchange.trade.repository.TradeRepository;

import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.repository.UserRepository;

import com.tradex.exchange.wallet.service.WalletService;
import com.tradex.exchange.wallet.dto.WalletResponse;

import com.tradex.exchange.portfolio.model.Holding;
import com.tradex.exchange.portfolio.repository.HoldingRepository;
import com.tradex.exchange.portfolio.service.PortfolioService;

import com.tradex.exchange.ledger.model.AccountType;
import com.tradex.exchange.ledger.service.LedgerService;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

abstract class TradeExecutionTestSupport {

    @Autowired
    protected TradeExecutionService tradeExecutionService;

    @Autowired
    protected OrderRepository orderRepository;

    @Autowired
    protected TradeRepository tradeRepository;

    @Autowired
    protected StockRepository stockRepository;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected WalletService walletService;

    @Autowired
    protected PortfolioService portfolioService;

    @Autowired
    protected HoldingRepository holdingRepository;

    @Autowired
    protected LedgerService ledgerService;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    protected Long buyerId;
    protected Long sellerId;
    protected Long stockId;

    protected Long buyerWalletId;
    protected Long sellerWalletId;


    @BeforeEach
    void setUpTradeEnvironment() {

        assertEquals(
            "tradex_test_db",
            jdbcTemplate.queryForObject(
                "SELECT current_database()",
                String.class
            )
        );

        buyerId = createUser("Trade Buyer");

        sellerId = createUser("Trade Seller");

        buyerWalletId = walletService
            .createWallet(buyerId)
            .walletId();

        sellerWalletId = walletService
            .createWallet(sellerId)
            .walletId();

        stockId = createStock();

        portfolioService.creditShares(
            sellerId,
            stockId,
            100,
            money("3200")
        );
    }


    protected Long createUser(String name) {

        User user = new User();

        user.setFullName(name);

        user.setEmail(
            UUID.randomUUID() + "@test.tradex.local"
        );

        user.setPasswordHash(
            "integration-test-only"
        );

        return userRepository
            .saveAndFlush(user)
            .getId();
    }


    protected Long createStock() {

        Stock stock = new Stock();

        stock.setSymbol(
            "T" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12)
                .toUpperCase(Locale.ROOT)
        );

        stock.setCompanyName(
            "Atomic Trade Test Stock"
        );

        stock.setCurrentPrice(money("3450"));

        stock.setPreviousClose(money("3400"));

        stock.setTotalVolume(0L);

        stock.setStatus(StockStatus.ACTIVE);

        return stockRepository
            .saveAndFlush(stock)
            .getId();
    }


    protected Order createBuyOrder(
        long quantity,
        String price
    ) {

        Order order = createOrder(
            buyerId,
            OrderSide.BUY,
            quantity,
            price
        );

        BigDecimal amount = money(price)
            .multiply(BigDecimal.valueOf(quantity));

        walletService.reserveFunds(
            buyerId,
            amount
        );

        ledgerService.recordFundReservation(
            buyerWalletId,
            amount,
            "ORDER_RESERVATION:" + order.getId()
        );

        return order;
    }


    protected Order createSellOrder(
        long quantity,
        String price
    ) {

        Order order = createOrder(
            sellerId,
            OrderSide.SELL,
            quantity,
            price
        );

        portfolioService.reserveShares(
            sellerId,
            stockId,
            quantity
        );

        return order;
    }


    protected Order createOrder(
        Long userId,
        OrderSide side,
        long quantity,
        String price
    ) {

        Order order = new Order();

        order.setUserId(userId);

        order.setStockId(stockId);

        order.setClientOrderId(
            UUID.randomUUID().toString()
        );

        order.setSide(side);

        order.setOrderType(OrderType.LIMIT);

        order.setStatus(OrderStatus.OPEN);

        order.setPrice(money(price));

        order.setQuantity(quantity);

        order.setFilledQuantity(0L);

        return orderRepository.saveAndFlush(order);
    }


    protected MatchResult match(
        Order buy,
        Order sell,
        long quantity,
        String price
    ) {

        BigDecimal executionPrice = money(price);

        return new MatchResult(
            stockId,
            buy.getId(),
            sell.getId(),
            buy.getUserId(),
            sell.getUserId(),
            executionPrice,
            quantity,
            executionPrice.multiply(
                BigDecimal.valueOf(quantity)
            )
        );
    }


    protected Order getOrder(Long orderId) {

        return orderRepository
            .findById(orderId)
            .orElseThrow();
    }


    protected Stock getStock() {

        return stockRepository
            .findById(stockId)
            .orElseThrow();
    }


    protected Holding getHolding(Long userId) {

        return holdingRepository
            .findByUserIdAndStockId(userId, stockId)
            .orElseThrow();
    }


    protected void assertOrder(
        Long orderId,
        long filled,
        long remaining,
        OrderStatus status
    ) {

        Order order = getOrder(orderId);

        assertEquals(
            filled,
            order.getFilledQuantity().longValue()
        );

        assertEquals(
            remaining,
            order.getRemainingQuantity().longValue()
        );

        assertEquals(status, order.getStatus());
    }


    protected void assertWallet(
        Long userId,
        String available,
        String locked
    ) {

        WalletResponse wallet =
            walletService.getWallet(userId);

        assertMoney(
            available,
            wallet.availableBalance()
        );

        assertMoney(
            locked,
            wallet.lockedBalance()
        );
    }


    protected void assertHolding(
        Long userId,
        long available,
        long locked
    ) {

        Holding holding = getHolding(userId);

        assertEquals(
            available,
            holding.getAvailableQuantity()
        );

        assertEquals(
            locked,
            holding.getLockedQuantity()
        );
    }


    protected long tradeCount() {

        Long count = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM trades
            WHERE stock_id = ?
            """,
            Long.class,
            stockId
        );

        assertNotNull(count);

        return count;
    }


    protected long ledgerTransactionCount() {

        Long count = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(DISTINCT t.id)
            FROM ledger_transactions t
            JOIN ledger_entries e
                ON e.transaction_id = t.id
            WHERE e.wallet_id IN (?, ?)
            """,
            Long.class,
            buyerWalletId,
            sellerWalletId
        );

        assertNotNull(count);

        return count;
    }


    protected void assertReconciled(
        Long userId,
        Long walletId
    ) {

        WalletResponse wallet =
            walletService.getWallet(userId);

        BigDecimal available =
            ledgerService.getAccountBalance(
                walletId,
                AccountType.AVAILABLE_FUNDS
            );

        BigDecimal locked =
            ledgerService.getAccountBalance(
                walletId,
                AccountType.LOCKED_FUNDS
            );

        assertEquals(
            0,
            wallet.availableBalance()
                .compareTo(available)
        );

        assertEquals(
            0,
            wallet.lockedBalance()
                .compareTo(locked)
        );
    }


    protected void assertBothWalletsReconciled() {

        assertReconciled(
            buyerId,
            buyerWalletId
        );

        assertReconciled(
            sellerId,
            sellerWalletId
        );
    }


    protected BigDecimal money(String value) {

        return new BigDecimal(value).setScale(2);
    }


    protected void assertMoney(
        String expected,
        BigDecimal actual
    ) {

        assertNotNull(actual);

        assertEquals(
            0,
            new BigDecimal(expected).compareTo(actual),
            "Expected: " + expected +
            ", Actual: " + actual
        );
    }
}