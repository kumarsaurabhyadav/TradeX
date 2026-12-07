package com.tradex.exchange.papertrading.service;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.papertrading.dto.PlacePaperOrderRequest;
import com.tradex.exchange.papertrading.model.PaperOrderSide;
import com.tradex.exchange.papertrading.model.PaperOrderType;

import static org.junit.jupiter.api.Assertions.*;

class PaperOrderValidationServiceTest {

    private final PaperOrderValidationService service =
        new PaperOrderValidationService();


    @Test
    void shouldAcceptValidMarketOrder() {

        assertDoesNotThrow(() ->
            service.validateRequest(
                new PlacePaperOrderRequest(
                    "order-001",
                    "INFY",
                    PaperOrderSide.BUY,
                    PaperOrderType.MARKET,
                    null,
                    10L
                )
            )
        );
    }


    @Test
    void shouldAcceptValidLimitOrder() {

        assertDoesNotThrow(() ->
            service.validateRequest(
                new PlacePaperOrderRequest(
                    "order-002",
                    "INFY",
                    PaperOrderSide.BUY,
                    PaperOrderType.LIMIT,
                    new BigDecimal("1150.00"),
                    10L
                )
            )
        );
    }


    @Test
    void shouldRejectMarketOrderWithLimitPrice() {

        assertThrows(
            ResponseStatusException.class,
            () -> service.validateOrderPrice(
                PaperOrderType.MARKET,
                new BigDecimal("100.00")
            )
        );
    }


    @Test
    void shouldRejectLimitOrderWithoutPrice() {

        assertThrows(
            ResponseStatusException.class,
            () -> service.validateOrderPrice(
                PaperOrderType.LIMIT,
                null
            )
        );
    }


    @Test
    void shouldRejectZeroQuantity() {

        assertThrows(
            ResponseStatusException.class,
            () -> service.validateQuantity(0L)
        );
    }


    @Test
    void shouldRejectNegativeQuantity() {

        assertThrows(
            ResponseStatusException.class,
            () -> service.validateQuantity(-10L)
        );
    }


    @Test
    void shouldRejectExcessiveQuantity() {

        assertThrows(
            ResponseStatusException.class,
            () -> service.validateQuantity(100001L)
        );
    }


    @Test
    void shouldRejectZeroPrice() {

        assertThrows(
            ResponseStatusException.class,
            () -> service.validatePrice(BigDecimal.ZERO)
        );
    }


    @Test
    void shouldRejectNegativePrice() {

        assertThrows(
            ResponseStatusException.class,
            () -> service.validatePrice(
                new BigDecimal("-100.00")
            )
        );
    }


    @Test
    void shouldRejectUnsupportedPricePrecision() {

        assertThrows(
            ResponseStatusException.class,
            () -> service.validatePrice(
                new BigDecimal("100.123")
            )
        );
    }


    @Test
    void shouldNormalizeStockSymbol() {

        assertEquals(
            "INFY",
            service.normalizeSymbol(" infy-eq ")
        );
    }


    @Test
    void shouldRejectBlankSymbol() {

        assertThrows(
            ResponseStatusException.class,
            () -> service.normalizeSymbol(" ")
        );
    }


    @Test
    void shouldRejectBlankClientOrderId() {

        assertThrows(
            ResponseStatusException.class,
            () -> service.validateClientOrderId(" ")
        );
    }


    @Test
    void shouldCalculateOrderValue() {

        BigDecimal amount =
            service.calculateOrderValue(
                new BigDecimal("1150.25"),
                10L
            );

        assertEquals(
            new BigDecimal("11502.50"),
            amount
        );
    }


    @Test
    void shouldRejectOrderValueOverflow() {

        assertThrows(
            ResponseStatusException.class,
            () -> service.calculateOrderValue(
                new BigDecimal("99999999999999999.99"),
                100000L
            )
        );
    }


    @Test
    void shouldRejectNullRequest() {

        assertThrows(
            ResponseStatusException.class,
            () -> service.validateRequest(null)
        );
    }
}