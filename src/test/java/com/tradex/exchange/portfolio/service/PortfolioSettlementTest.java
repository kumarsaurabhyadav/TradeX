package com.tradex.exchange.portfolio.service;

import com.tradex.exchange.portfolio.dto.PortfolioSettlementResponse;
import com.tradex.exchange.portfolio.model.Holding;
import com.tradex.exchange.portfolio.repository.HoldingRepository;

import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.repository.StockRepository;

import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PortfolioSettlementTest {

    @Mock
    private HoldingRepository holdingRepository;

    @Mock
    private StockRepository stockRepository;

    @Mock
    private UserRepository userRepository;

    private PortfolioService portfolioService;

    private Holding buyerHolding;

    private Holding sellerHolding;

    private static final Long BUYER_ID = 10L;

    private static final Long SELLER_ID = 20L;

    private static final Long STOCK_ID = 1L;


    // ==============================
    // TEST SETUP
    // ==============================

    @BeforeEach
    void setUp() {

        portfolioService = new PortfolioService(
            holdingRepository,
            stockRepository,
            userRepository
        );

        buyerHolding = createHolding(
            101L,
            BUYER_ID,
            20,
            0,
            "3000"
        );

        sellerHolding = createHolding(
            102L,
            SELLER_ID,
            70,
            30,
            "3200"
        );
    }


    // ==============================
    // TEST 1: FULL SETTLEMENT
    // ==============================

    @Test
    void shouldSettleFullReservedQuantity() {

        mockExistingHoldings();

        PortfolioSettlementResponse response =
            settle(30, "3500");

        assertEquals(
            30L,
            response.executionQuantity()
        );

        assertEquals(
            50L,
            response.buyerAvailableQuantity()
        );

        assertEquals(
            0L,
            response.sellerLockedQuantity()
        );

        assertEquals(
            70L,
            response.sellerTotalQuantity()
        );

        verify(holdingRepository).save(buyerHolding);

        verify(holdingRepository).save(sellerHolding);

        verify(holdingRepository).flush();
    }


    // ==============================
    // TEST 2: PARTIAL SETTLEMENT
    // ==============================

    @Test
    void shouldSettlePartialQuantity() {

        mockExistingHoldings();

        PortfolioSettlementResponse response =
            settle(10, "3480");

        assertEquals(
            30L,
            response.buyerAvailableQuantity()
        );

        assertEquals(
            20L,
            response.sellerLockedQuantity()
        );

        assertEquals(
            90L,
            response.sellerTotalQuantity()
        );

        assertEquals(
            70L,
            response.sellerAvailableQuantity()
        );
    }


    // ==============================
    // TEST 3: NEW BUYER HOLDING
    // ==============================

    @Test
    void shouldCreateNewBuyerHolding() {

        mockUsersAndStock();

        when(
            holdingRepository.findForUpdate(
                SELLER_ID,
                STOCK_ID
            )
        ).thenReturn(Optional.of(sellerHolding));

        Holding[] createdHolding = new Holding[1];

        when(
            holdingRepository.findForUpdate(
                BUYER_ID,
                STOCK_ID
            )
        ).thenAnswer(invocation ->
            Optional.ofNullable(createdHolding[0])
        );

        when(
            holdingRepository.save(any(Holding.class))
        ).thenAnswer(invocation -> {

            Holding holding = invocation.getArgument(0);

            if (BUYER_ID.equals(holding.getUserId())) {

                holding.setId(103L);

                createdHolding[0] = holding;
            }

            return holding;
        });

        PortfolioSettlementResponse response =
            settle(10, "3480");

        assertNotNull(createdHolding[0]);

        assertEquals(
            103L,
            response.buyerHoldingId()
        );

        assertEquals(
            BUYER_ID,
            createdHolding[0].getUserId()
        );

        assertEquals(
            STOCK_ID,
            createdHolding[0].getStockId()
        );

        assertEquals(
            10L,
            response.buyerAvailableQuantity()
        );

        assertEquals(
            0L,
            response.buyerLockedQuantity()
        );

        assertMoney(
            "3480.0000",
            response.buyerAverageBuyPrice()
        );
    }


    // ==============================
    // TEST 4: EXISTING BUYER HOLDING
    // ==============================

    @Test
    void shouldUpdateExistingBuyerHolding() {

        mockExistingHoldings();

        PortfolioSettlementResponse response =
            settle(10, "3500");

        assertEquals(
            101L,
            response.buyerHoldingId()
        );

        assertEquals(
            30L,
            buyerHolding.getAvailableQuantity()
        );

        assertEquals(
            30L,
            buyerHolding.getTotalQuantity()
        );

        verify(holdingRepository).save(buyerHolding);
    }


    // ==============================
    // TEST 5: WEIGHTED AVERAGE PRICE
    // ==============================

    @Test
    void shouldCalculateWeightedAverageBuyPrice() {

        mockExistingHoldings();

        PortfolioSettlementResponse response =
            settle(10, "3480");

        /*
         * Existing investment = 20 × 3000
         *                     = 60000
         *
         * New investment = 10 × 3480
         *                = 34800
         *
         * Total investment = 94800
         *
         * Total shares = 30
         *
         * Average = 94800 / 30
         *         = 3160.0000
         */

        assertMoney(
            "3160.0000",
            response.buyerAverageBuyPrice()
        );

        assertEquals(
            4,
            response.buyerAverageBuyPrice().scale()
        );

        assertMoney(
            "3200",
            response.sellerAverageBuyPrice()
        );
    }


    // ==============================
    // TEST 6: SELLER COST BASIS RESET
    // ==============================

    @Test
    void shouldResetSellerAverageWhenHoldingBecomesEmpty() {

        sellerHolding.setAvailableQuantity(0L);

        sellerHolding.setLockedQuantity(30L);

        mockExistingHoldings();

        PortfolioSettlementResponse response =
            settle(30, "3500");

        assertEquals(
            0L,
            response.sellerAvailableQuantity()
        );

        assertEquals(
            0L,
            response.sellerLockedQuantity()
        );

        assertEquals(
            0L,
            response.sellerTotalQuantity()
        );

        assertMoney(
            "0",
            response.sellerAverageBuyPrice()
        );
    }


    // ==============================
    // TEST 7: PRESERVE BUYER LOCKED SHARES
    // ==============================

    @Test
    void shouldPreserveBuyerExistingLockedShares() {

        buyerHolding.setAvailableQuantity(15L);

        buyerHolding.setLockedQuantity(5L);

        mockExistingHoldings();

        PortfolioSettlementResponse response =
            settle(10, "3480");

        assertEquals(
            25L,
            response.buyerAvailableQuantity()
        );

        assertEquals(
            5L,
            response.buyerLockedQuantity()
        );

        assertEquals(
            30L,
            response.buyerTotalQuantity()
        );

        assertMoney(
            "3160.0000",
            response.buyerAverageBuyPrice()
        );
    }


    // ==============================
    // TEST 8: INSUFFICIENT LOCKED SHARES
    // ==============================

    @Test
    void shouldRejectInsufficientLockedShares() {

        mockUsersAndStock();

        when(
            holdingRepository.findForUpdate(
                SELLER_ID,
                STOCK_ID
            )
        ).thenReturn(Optional.of(sellerHolding));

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

        assertEquals(
            30L,
            sellerHolding.getLockedQuantity()
        );

        assertEquals(
            20L,
            buyerHolding.getAvailableQuantity()
        );

        verify(
            holdingRepository,
            never()
        ).save(any(Holding.class));

        verify(
            holdingRepository,
            never()
        ).flush();

        verify(
            holdingRepository,
            never()
        ).findForUpdate(BUYER_ID, STOCK_ID);
    }


    // ==============================
    // TEST 9: SELF-TRADING
    // ==============================

    @Test
    void shouldRejectSelfTrading() {

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> portfolioService.settleTrade(
                    BUYER_ID,
                    BUYER_ID,
                    STOCK_ID,
                    10,
                    money("3500")
                )
            );

        assertEquals(
            HttpStatus.CONFLICT,
            exception.getStatusCode()
        );

        assertEquals(
            "Self-trading is not allowed",
            exception.getReason()
        );

        verifyNoInteractions(
            holdingRepository,
            stockRepository,
            userRepository
        );
    }


    // ==============================
    // TEST 10: ZERO QUANTITY
    // ==============================

    @Test
    void shouldRejectZeroQuantity() {

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> settle(0, "3500")
            );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.getStatusCode()
        );

        assertEquals(
            "Quantity must be greater than zero",
            exception.getReason()
        );

        verifyNoInteractions(
            holdingRepository,
            stockRepository,
            userRepository
        );
    }


    // ==============================
    // TEST 11: NEGATIVE QUANTITY
    // ==============================

    @Test
    void shouldRejectNegativeQuantity() {

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> settle(-10, "3500")
            );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.getStatusCode()
        );

        verifyNoInteractions(
            holdingRepository,
            stockRepository,
            userRepository
        );
    }


    // ==============================
    // TEST 12: INVALID EXECUTION PRICE
    // ==============================

    @Test
    void shouldRejectInvalidExecutionPrice() {

        ResponseStatusException zeroPrice =
            assertThrows(
                ResponseStatusException.class,
                () -> settle(10, "0")
            );

        ResponseStatusException negativePrice =
            assertThrows(
                ResponseStatusException.class,
                () -> settle(10, "-3500")
            );

        ResponseStatusException nullPrice =
            assertThrows(
                ResponseStatusException.class,
                () -> portfolioService.settleTrade(
                    BUYER_ID,
                    SELLER_ID,
                    STOCK_ID,
                    10,
                    null
                )
            );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            zeroPrice.getStatusCode()
        );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            negativePrice.getStatusCode()
        );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            nullPrice.getStatusCode()
        );

        verifyNoInteractions(
            holdingRepository,
            stockRepository,
            userRepository
        );
    }


    // ==============================
    // TEST 13: INVALID PRICE PRECISION
    // ==============================

    @Test
    void shouldRejectInvalidExecutionPricePrecision() {

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> portfolioService.settleTrade(
                    BUYER_ID,
                    SELLER_ID,
                    STOCK_ID,
                    10,
                    new BigDecimal("3500.123")
                )
            );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.getStatusCode()
        );

        assertEquals(
            "Invalid execution price precision",
            exception.getReason()
        );

        verifyNoInteractions(
            holdingRepository,
            stockRepository,
            userRepository
        );
    }


    // ==============================
    // TEST 14: DETERMINISTIC LOCKING
    // ==============================

    @Test
    void shouldLockUsersInAscendingIdOrder() {

        /*
         * Buyer ID  = 20
         * Seller ID = 10
         *
         * Expected initial locking:
         *
         * User 10 -> User 20
         */

        buyerHolding = createHolding(
            101L,
            20L,
            20,
            0,
            "3000"
        );

        sellerHolding = createHolding(
            102L,
            10L,
            70,
            30,
            "3200"
        );

        when(
            userRepository.findByIdForUpdate(10L)
        ).thenReturn(Optional.of(new User()));

        when(
            userRepository.findByIdForUpdate(20L)
        ).thenReturn(Optional.of(new User()));

        when(
            stockRepository.findById(STOCK_ID)
        ).thenReturn(Optional.of(new Stock()));

        when(
            holdingRepository.findForUpdate(
                10L,
                STOCK_ID
            )
        ).thenReturn(Optional.of(sellerHolding));

        when(
            holdingRepository.findForUpdate(
                20L,
                STOCK_ID
            )
        ).thenReturn(Optional.of(buyerHolding));

        PortfolioSettlementResponse response =
            portfolioService.settleTrade(
                20L,
                10L,
                STOCK_ID,
                10,
                money("3500")
            );

        InOrder inOrder = inOrder(
            userRepository,
            holdingRepository
        );

        // Both users must be locked before holdings.

        inOrder.verify(userRepository)
            .findByIdForUpdate(10L);

        inOrder.verify(userRepository)
            .findByIdForUpdate(20L);

        // Existing deductLockedShares() locks seller again.

        inOrder.verify(userRepository)
            .findByIdForUpdate(10L);

        inOrder.verify(holdingRepository)
            .findForUpdate(10L, STOCK_ID);

        assertEquals(
            30L,
            response.buyerAvailableQuantity()
        );

        assertEquals(
            20L,
            response.sellerLockedQuantity()
        );
    }


    // ==============================
    // TEST 15: SHARE CONSERVATION
    // ==============================

    @Test
    void shouldPreserveTotalShareQuantity() {

        mockExistingHoldings();

        long totalBefore =
            buyerHolding.getTotalQuantity()
            +
            sellerHolding.getTotalQuantity();

        PortfolioSettlementResponse response =
            settle(10, "3480");

        long totalAfter =
            response.buyerTotalQuantity()
            +
            response.sellerTotalQuantity();

        assertEquals(
            120L,
            totalBefore
        );

        assertEquals(
            totalBefore,
            totalAfter
        );

        assertEquals(
            120L,
            totalAfter
        );
    }


    // ==============================
    // HELPER: MOCK USERS AND STOCK
    // ==============================

    private void mockUsersAndStock() {

        when(
            userRepository.findByIdForUpdate(BUYER_ID)
        ).thenReturn(Optional.of(new User()));

        when(
            userRepository.findByIdForUpdate(SELLER_ID)
        ).thenReturn(Optional.of(new User()));

        when(
            stockRepository.findById(STOCK_ID)
        ).thenReturn(Optional.of(new Stock()));
    }


    // ==============================
    // HELPER: MOCK EXISTING HOLDINGS
    // ==============================

    private void mockExistingHoldings() {

        mockUsersAndStock();

        when(
            holdingRepository.findForUpdate(
                BUYER_ID,
                STOCK_ID
            )
        ).thenReturn(Optional.of(buyerHolding));

        when(
            holdingRepository.findForUpdate(
                SELLER_ID,
                STOCK_ID
            )
        ).thenReturn(Optional.of(sellerHolding));
    }


    // ==============================
    // HELPER: CREATE HOLDING
    // ==============================

    private Holding createHolding(

        Long holdingId,

        Long userId,

        long availableQuantity,

        long lockedQuantity,

        String averagePrice

    ) {

        Holding holding = new Holding();

        holding.setId(holdingId);

        holding.setUserId(userId);

        holding.setStockId(STOCK_ID);

        holding.setAvailableQuantity(
            availableQuantity
        );

        holding.setLockedQuantity(
            lockedQuantity
        );

        holding.setAverageBuyPrice(
            new BigDecimal(averagePrice).setScale(4)
        );

        return holding;
    }


    // ==============================
    // HELPER: EXECUTE SETTLEMENT
    // ==============================

    private PortfolioSettlementResponse settle(

        long quantity,

        String price

    ) {

        return portfolioService.settleTrade(
            BUYER_ID,
            SELLER_ID,
            STOCK_ID,
            quantity,
            money(price)
        );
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