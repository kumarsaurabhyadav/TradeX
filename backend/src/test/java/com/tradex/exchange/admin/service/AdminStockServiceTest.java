package com.tradex.exchange.admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.admin.dto.UpdateStockStatusRequest;
import com.tradex.exchange.admin.dto.RegisterStockRequest;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.model.StockStatus;
import com.tradex.exchange.stock.repository.StockRepository;
import com.tradex.exchange.stock.service.MarketInstrumentRegistrationService;
import com.tradex.exchange.user.model.User;


class AdminStockServiceTest {

    private static final Long STOCK_ID = 1L;

    private StockRepository stockRepository;

    private MarketInstrumentRegistrationService
        registrationService;

    private AdminIdentityService identityService;

    private AdminAuditService auditService;

    private AdminStockService service;

    private User admin;


    @BeforeEach
    void setUp() {

        stockRepository = mock(StockRepository.class);
        registrationService =
            mock(MarketInstrumentRegistrationService.class);
        identityService =
            mock(AdminIdentityService.class);
        auditService =
            mock(AdminAuditService.class);

        service = new AdminStockService(
            stockRepository,
            registrationService,
            identityService,
            auditService
        );

        admin = mock(User.class);

        when(admin.getId()).thenReturn(10L);

        when(identityService.requireActiveAdmin(
            "admin@example.com"
        )).thenReturn(admin);

    }


    @Test
    void updatesHaltedStockToActiveAndRecordsAudit() {

        Stock stock = createStock(
            StockStatus.HALTED
        );

        when(stockRepository.findByIdForUpdate(STOCK_ID))
            .thenReturn(Optional.of(stock));

        when(stockRepository.saveAndFlush(stock))
            .thenReturn(stock);

        var response = service.updateStatus(
            "admin@example.com",
            STOCK_ID,
            new UpdateStockStatusRequest(
                StockStatus.ACTIVE,
                "Resume trading after review"
            )
        );

        assertEquals(
            StockStatus.ACTIVE,
            response.status()
        );

        verify(auditService).recordAction(
            10L,
            "STOCK_STATUS_UPDATED",
            "STOCK",
            STOCK_ID,
            "HALTED",
            "ACTIVE",
            "Resume trading after review"
        );

    }


    @Test
    void rejectsTransitionFromDelistedStock() {

        Stock stock = createStock(
            StockStatus.DELISTED
        );

        when(stockRepository.findByIdForUpdate(STOCK_ID))
            .thenReturn(Optional.of(stock));

        assertThrows(
            ResponseStatusException.class,
            () -> service.updateStatus(
                "admin@example.com",
                STOCK_ID,
                new UpdateStockStatusRequest(
                    StockStatus.ACTIVE,
                    "Attempt invalid resume"
                )
            )
        );

    }


    @Test
    void registersInstrumentAndRecordsAudit() {

        Stock stock = createStock(
            StockStatus.ACTIVE
        );

        when(registrationService.registerNew("INFY"))
            .thenReturn(stock);

        var response = service.registerInstrument(
            "admin@example.com",
            new RegisterStockRequest(
                "INFY",
                "Register approved NSE instrument"
            )
        );

        assertEquals(
            "INFY",
            response.symbol()
        );

        verify(auditService).recordAction(
            10L,
            "STOCK_REGISTERED",
            "STOCK",
            STOCK_ID,
            null,
            "ACTIVE",
            "Register approved NSE instrument"
        );

    }


    @Test
    void rejectsDuplicateInstrumentRegistration() {

        when(registrationService.registerNew("INFY"))
            .thenThrow(
                new ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT,
                    "Already registered"
                )
            );

        assertThrows(
            ResponseStatusException.class,
            () -> service.registerInstrument(
                "admin@example.com",
                new RegisterStockRequest(
                    "INFY",
                    "Register duplicate instrument"
                )
            )
        );

    }


    private Stock createStock(StockStatus status) {

        Stock stock = new Stock();

        stock.setId(STOCK_ID);
        stock.setSymbol("INFY");
        stock.setCompanyName("Infosys");
        stock.setExchange("NSE");
        stock.setSymbolToken("123");
        stock.setTradingSymbol("INFY-EQ");
        stock.setStatus(status);

        return stock;

    }

}
