package com.tradex.exchange.papertrading.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.tradex.exchange.papertrading.dto.PlacePaperOrderRequest;
import com.tradex.exchange.papertrading.model.PaperOrder;
import com.tradex.exchange.papertrading.repository.PaperOrderRepository;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.repository.StockRepository;
import com.tradex.exchange.stock.service.MarketInstrumentRegistrationService;


class PaperTradingServiceTest {

    private PaperOrderRepository orderRepository;

    private StockRepository stockRepository;

    private MarketInstrumentRegistrationService
        registrationService;

    private PaperOrderValidationService validationService;

    private PaperMarketQuoteService marketQuoteService;

    private PaperOrderPlacementService placementService;

    private PaperAccountAccessService accountAccessService;

    private PaperTradingService service;


    @BeforeEach
    void setUp() {

        orderRepository =
            mock(PaperOrderRepository.class);

        stockRepository =
            mock(StockRepository.class);

        registrationService =
            mock(MarketInstrumentRegistrationService.class);

        validationService =
            mock(PaperOrderValidationService.class);

        marketQuoteService =
            mock(PaperMarketQuoteService.class);

        placementService =
            mock(PaperOrderPlacementService.class);

        accountAccessService =
            mock(PaperAccountAccessService.class);

        service = new PaperTradingService(
            orderRepository,
            stockRepository,
            registrationService,
            validationService,
            marketQuoteService,
            placementService,
            accountAccessService
        );

    }


    @Test
    void duplicateOrderRetryDoesNotRequestQuoteAgain() {

        PlacePaperOrderRequest request =
            new PlacePaperOrderRequest(
                "client-order",
                "INFY",
                com.tradex.exchange.papertrading.model
                    .PaperOrderSide.BUY,
                com.tradex.exchange.papertrading.model
                    .PaperOrderType.MARKET,
                null,
                10L
            );

        PaperOrder existing =
            mock(PaperOrder.class);

        Stock stock =
            mock(Stock.class);

        when(validationService.normalizeSymbol("INFY"))
            .thenReturn("INFY");

        when(orderRepository.findByUserIdAndClientOrderId(
            1L,
            "client-order"
        )).thenReturn(Optional.of(existing));

        when(existing.getStockId()).thenReturn(2L);
        when(existing.getUserId()).thenReturn(1L);

        when(stockRepository.findById(2L))
            .thenReturn(Optional.of(stock));

        when(stock.getSymbol()).thenReturn("INFY");
        when(stock.getId()).thenReturn(2L);

        var response =
            service.placeOrder(1L, request);

        assertEquals(
            1L,
            response.userId()
        );

        verify(marketQuoteService, never())
            .getExecutionQuote(any());

        verify(placementService, never())
            .placeOrder(
                eq(1L),
                eq(2L),
                eq(request),
                any()
            );

    }

}
