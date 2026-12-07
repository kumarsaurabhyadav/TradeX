package com.tradex.exchange.portfolio.service;

import com.tradex.exchange.portfolio.dto.PortfolioSettlementResponse;
import com.tradex.exchange.portfolio.model.Holding;
import com.tradex.exchange.portfolio.repository.HoldingRepository;

import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.model.StockStatus;
import com.tradex.exchange.stock.repository.StockRepository;

import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class PortfolioSettlementIntegrationTest {

    @Autowired
    private PortfolioService portfolioService;

    @Autowired
    private HoldingRepository holdingRepository;

    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long buyerId;

    private Long sellerId;

    private Long stockId;


    // ==============================
    // TEST SETUP
    // ==============================

    @BeforeEach
    void setUp() {

        String database = jdbcTemplate.queryForObject(
            "SELECT current_database()",
            String.class
        );

        assertEquals(
            "tradex_test_db",
            database,
            "Integration tests must use the test database"
        );

        buyerId = createUser("Portfolio Buyer");

        sellerId = createUser("Portfolio Seller");

        stockId = createStock();

        // Buyer initially owns 20 shares.

        portfolioService.creditShares(
            buyerId,
            stockId,
            20,
            money("3000")
        );

        // Seller initially owns 100 shares.

        portfolioService.creditShares(
            sellerId,
            stockId,
            100,
            money("3200")
        );

        // Seller reserves 30 shares.

        portfolioService.reserveShares(
            sellerId,
            stockId,
            30
        );
    }


    // ==============================
    // TEST 1: FULL SETTLEMENT
    // ==============================

    @Test
    void shouldSettleFullReservedQuantity() {

        PortfolioSettlementResponse response =
            settle(30, "3500");

        assertEquals(
            30L,
            response.executionQuantity()
        );

        assertHolding(
            buyerId,
            50,
            0,
            "3300"
        );

        assertHolding(
            sellerId,
            70,
            0,
            "3200"
        );
    }


    // ==============================
    // TEST 2: PARTIAL SETTLEMENT
    // ==============================

    @Test
    void shouldSettlePartialReservedQuantity() {

        settle(10, "3480");

        assertHolding(
            buyerId,
            30,
            0,
            "3160"
        );

        assertHolding(
            sellerId,
            70,
            20,
            "3200"
        );
    }


    // ==============================
    // TEST 3: NEW BUYER HOLDING
    // ==============================

    @Test
    void shouldCreateNewBuyerHoldingInDatabase() {

        Long newBuyerId =
            createUser("First Time Buyer");

        assertTrue(
            holdingRepository.findByUserIdAndStockId(
                newBuyerId,
                stockId
            ).isEmpty()
        );

        PortfolioSettlementResponse response =
            portfolioService.settleTrade(
                newBuyerId,
                sellerId,
                stockId,
                10,
                money("3480")
            );

        assertNotNull(
            response.buyerHoldingId()
        );

        Holding holding = getHolding(newBuyerId);

        assertEquals(
            response.buyerHoldingId(),
            holding.getId()
        );

        assertHolding(
            newBuyerId,
            10,
            0,
            "3480"
        );

        assertHolding(
            sellerId,
            70,
            20,
            "3200"
        );
    }


    // ==============================
    // TEST 4: WEIGHTED AVERAGE PRICE
    // ==============================

    @Test
    void shouldPersistWeightedAverageBuyPrice() {

        Long originalHoldingId =
            getHolding(buyerId).getId();

        settle(10, "3480");

        settle(5, "3500");

        Holding updatedHolding =
            getHolding(buyerId);

        assertEquals(
            originalHoldingId,
            updatedHolding.getId()
        );

        assertHolding(
            buyerId,
            35,
            0,
            "3208.5714"
        );

        assertHolding(
            sellerId,
            70,
            15,
            "3200"
        );

        assertEquals(
            4,
            updatedHolding.getAverageBuyPrice().scale()
        );
    }


    // ==============================
    // TEST 5: SELLER COST BASIS RESET
    // ==============================

    @Test
    void shouldResetSellerAverageAfterSellingAllShares() {

        // Reserve remaining 70 available shares.

        portfolioService.reserveShares(
            sellerId,
            stockId,
            70
        );

        settle(100, "3500");

        assertHolding(
            sellerId,
            0,
            0,
            "0"
        );

        assertHolding(
            buyerId,
            120,
            0,
            "3416.6667"
        );
    }


    // ==============================
    // TEST 6: INSUFFICIENT LOCKED SHARES
    // ==============================

    @Test
    void shouldRejectInsufficientLockedShares() {

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> settle(40, "3500")
            );

        assertEquals(
            HttpStatus.CONFLICT,
            exception.getStatusCode()
        );

        assertEquals(
            "Insufficient locked shares",
            exception.getReason()
        );

        assertHolding(
            buyerId,
            20,
            0,
            "3000"
        );

        assertHolding(
            sellerId,
            70,
            30,
            "3200"
        );
    }


    // ==============================
    // TEST 7: TRANSACTION ROLLBACK
    // ==============================

    @Test
    void shouldRollbackSellerDeductionWhenBuyerCreditFails() {

        Holding buyerHolding =
            getHolding(buyerId);

        // Force buyer quantity to maximum long value.
        // Adding more shares must cause numeric overflow.

        buyerHolding.setAvailableQuantity(
            Long.MAX_VALUE
        );

        buyerHolding.setLockedQuantity(0L);

        holdingRepository.saveAndFlush(
            buyerHolding
        );

        Holding sellerBefore =
            getHolding(sellerId);

        Long sellerVersionBefore =
            sellerBefore.getVersion();

        Long buyerVersionBefore =
            getHolding(buyerId).getVersion();

        assertThrows(
            ArithmeticException.class,
            () -> settle(10, "3500")
        );

        // Seller deduction must be rolled back.

        assertHolding(
            sellerId,
            70,
            30,
            "3200"
        );

        assertHolding(
            buyerId,
            Long.MAX_VALUE,
            0,
            "3000"
        );

        assertEquals(
            sellerVersionBefore,
            getHolding(sellerId).getVersion()
        );

        assertEquals(
            buyerVersionBefore,
            getHolding(buyerId).getVersion()
        );
    }


    // ==============================
    // TEST 8: BUYER LOCKED SHARES
    // ==============================

    @Test
    void shouldPreserveBuyerExistingLockedShares() {

        portfolioService.reserveShares(
            buyerId,
            stockId,
            5
        );

        settle(10, "3480");

        assertHolding(
            buyerId,
            25,
            5,
            "3160"
        );

        assertHolding(
            sellerId,
            70,
            20,
            "3200"
        );
    }


    // ==============================
    // TEST 9: SHARE CONSERVATION
    // ==============================

    @Test
    void shouldPreserveTotalSharesInDatabase() {

        long totalBefore =
            totalStockQuantity();

        settle(10, "3480");

        settle(5, "3500");

        settle(15, "3500");

        long totalAfter =
            totalStockQuantity();

        assertEquals(
            120L,
            totalBefore
        );

        assertEquals(
            totalBefore,
            totalAfter
        );

        assertEquals(
            50L,
            getHolding(buyerId).getTotalQuantity()
        );

        assertEquals(
            70L,
            getHolding(sellerId).getTotalQuantity()
        );
    }


    // ==============================
    // TEST 10: MISSING STOCK
    // ==============================

    @Test
    void shouldRejectSettlementForMissingStock() {

        Long missingStockId = Long.MAX_VALUE;

        assertFalse(
            stockRepository.existsById(
                missingStockId
            )
        );

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> portfolioService.settleTrade(
                    buyerId,
                    sellerId,
                    missingStockId,
                    10,
                    money("3500")
                )
            );

        assertEquals(
            HttpStatus.NOT_FOUND,
            exception.getStatusCode()
        );

        assertEquals(
            "Stock not found",
            exception.getReason()
        );

        assertHolding(
            buyerId,
            20,
            0,
            "3000"
        );

        assertHolding(
            sellerId,
            70,
            30,
            "3200"
        );
    }


    // ==============================
    // HELPER: CREATE USER
    // ==============================

    private Long createUser(String name) {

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


    // ==============================
    // HELPER: CREATE STOCK
    // ==============================

    private Long createStock() {

        Stock stock = new Stock();

        String symbol = "T" +
            UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12)
                .toUpperCase(java.util.Locale.ROOT);

        stock.setSymbol(symbol);

        stock.setCompanyName(
            "Portfolio Integration Test Stock"
        );

        stock.setCurrentPrice(
            money("3500")
        );

        stock.setPreviousClose(
            money("3450")
        );

        stock.setTotalVolume(0L);

        stock.setStatus(
            StockStatus.ACTIVE
        );

        return stockRepository
            .saveAndFlush(stock)
            .getId();
    }


    // ==============================
    // HELPER: EXECUTE SETTLEMENT
    // ==============================

    private PortfolioSettlementResponse settle(
        long quantity,
        String executionPrice
    ) {

        return portfolioService.settleTrade(
            buyerId,
            sellerId,
            stockId,
            quantity,
            money(executionPrice)
        );
    }


    // ==============================
    // HELPER: GET HOLDING
    // ==============================

    private Holding getHolding(Long userId) {

        return holdingRepository
            .findByUserIdAndStockId(
                userId,
                stockId
            )
            .orElseThrow(() ->
                new AssertionError(
                    "Holding not found for user: " + userId
                )
            );
    }


    // ==============================
    // HELPER: VERIFY HOLDING
    // ==============================

    private void assertHolding(
        Long userId,
        long expectedAvailable,
        long expectedLocked,
        String expectedAverage
    ) {

        Holding holding =
            getHolding(userId);

        assertEquals(
            expectedAvailable,
            holding.getAvailableQuantity(),
            "Incorrect available quantity"
        );

        assertEquals(
            expectedLocked,
            holding.getLockedQuantity(),
            "Incorrect locked quantity"
        );

        assertEquals(
            Math.addExact(
                expectedAvailable,
                expectedLocked
            ),
            holding.getTotalQuantity(),
            "Incorrect total quantity"
        );

        assertMoney(
            expectedAverage,
            holding.getAverageBuyPrice()
        );
    }


    // ==============================
    // HELPER: TOTAL STOCK QUANTITY
    // ==============================

    private long totalStockQuantity() {

        Long quantity = jdbcTemplate.queryForObject(
            """
            SELECT COALESCE(
                SUM(available_quantity + locked_quantity),
                0
            )
            FROM holdings
            WHERE stock_id = ?
            """,
            Long.class,
            stockId
        );

        assertNotNull(quantity);

        return quantity;
    }


    // ==============================
    // HELPER: MONEY
    // ==============================

    private BigDecimal money(String value) {

        return new BigDecimal(value).setScale(2);
    }


    // ==============================
    // HELPER: ASSERT MONEY
    // ==============================

    private void assertMoney(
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