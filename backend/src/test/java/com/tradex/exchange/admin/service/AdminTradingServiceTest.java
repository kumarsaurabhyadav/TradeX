package com.tradex.exchange.admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.tradex.exchange.admin.dto.CancelPaperOrderRequest;
import com.tradex.exchange.admin.repository.AdminTradingRepository;
import com.tradex.exchange.papertrading.dto.PaperOrderResponse;
import com.tradex.exchange.papertrading.model.PaperOrder;
import com.tradex.exchange.papertrading.model.PaperOrderSide;
import com.tradex.exchange.papertrading.model.PaperOrderStatus;
import com.tradex.exchange.papertrading.model.PaperOrderType;
import com.tradex.exchange.papertrading.service.PaperOrderCancellationResult;
import com.tradex.exchange.papertrading.service.PaperOrderCancellationService;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.repository.StockRepository;
import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.repository.UserRepository;


class AdminTradingServiceTest {

    private static final Long ORDER_ID = 1L;

    private static final Long USER_ID = 2L;

    private static final Long STOCK_ID = 3L;

    private AdminTradingRepository tradingRepository;

    private UserRepository userRepository;

    private StockRepository stockRepository;

    private AdminIdentityService identityService;

    private AdminAuditService auditService;

    private PaperOrderCancellationService
        cancellationService;

    private AdminTradingService service;


    @BeforeEach
    void setUp() {

        tradingRepository =
            mock(AdminTradingRepository.class);

        userRepository =
            mock(UserRepository.class);

        stockRepository =
            mock(StockRepository.class);

        identityService =
            mock(AdminIdentityService.class);

        auditService =
            mock(AdminAuditService.class);

        cancellationService =
            mock(PaperOrderCancellationService.class);

        service = new AdminTradingService(
            tradingRepository,
            userRepository,
            stockRepository,
            identityService,
            auditService,
            cancellationService
        );

    }


    @Test
    void recordsAuditForSuccessfulAdministrativeCancellation() {

        User admin = mock(User.class);

        when(admin.getId()).thenReturn(10L);

        when(identityService.requireActiveAdmin(
            "admin@example.com"
        )).thenReturn(admin);

        PaperOrder order = createOrder();

        when(tradingRepository.findOrderById(ORDER_ID))
            .thenReturn(Optional.of(order));

        when(cancellationService.cancelOrderByAdmin(ORDER_ID))
            .thenReturn(
                new PaperOrderCancellationResult(
                    PaperOrderResponse.from(order, "INFY"),
                    true
                )
            );

        mockLookupEntities();

        var response = service.cancelOrder(
            "admin@example.com",
            ORDER_ID,
            new CancelPaperOrderRequest(
                "Administrative cancellation"
            )
        );

        assertEquals(
            PaperOrderStatus.CANCELLED,
            response.status()
        );

        verify(auditService).recordAction(
            10L,
            "PAPER_ORDER_CANCELLED",
            "PAPER_ORDER",
            ORDER_ID,
            "OPEN",
            "CANCELLED",
            "Administrative cancellation"
        );

    }


    @Test
    void doesNotRecordDuplicateCancellationAudit() {

        User admin = mock(User.class);

        when(admin.getId()).thenReturn(10L);

        when(identityService.requireActiveAdmin(
            "admin@example.com"
        )).thenReturn(admin);

        PaperOrder order = createOrder();

        when(tradingRepository.findOrderById(ORDER_ID))
            .thenReturn(Optional.of(order));

        when(cancellationService.cancelOrderByAdmin(ORDER_ID))
            .thenReturn(
                new PaperOrderCancellationResult(
                    PaperOrderResponse.from(order, "INFY"),
                    false
                )
            );

        mockLookupEntities();

        service.cancelOrder(
            "admin@example.com",
            ORDER_ID,
            new CancelPaperOrderRequest(
                "Duplicate cancellation"
            )
        );

        verify(auditService, never()).recordAction(
            10L,
            "PAPER_ORDER_CANCELLED",
            "PAPER_ORDER",
            ORDER_ID,
            "OPEN",
            "CANCELLED",
            "Duplicate cancellation"
        );

    }


    private PaperOrder createOrder() {

        PaperOrder order = new PaperOrder();

        order.setId(ORDER_ID);
        order.setUserId(USER_ID);
        order.setStockId(STOCK_ID);
        order.setClientOrderId("client-order");
        order.setSide(PaperOrderSide.BUY);
        order.setOrderType(PaperOrderType.LIMIT);
        order.setStatus(PaperOrderStatus.CANCELLED);
        order.setQuantity(10L);
        order.setFilledQuantity(0L);
        order.setCreatedAt(Instant.now());
        order.setUpdatedAt(Instant.now());

        return order;

    }


    private void mockLookupEntities() {

        User user = mock(User.class);

        when(user.getId()).thenReturn(USER_ID);
        when(user.getEmail()).thenReturn("trader@example.com");

        when(userRepository.findAllById(
            anyIterable()
        )).thenReturn(List.of(user));

        Stock stock = mock(Stock.class);

        when(stock.getId()).thenReturn(STOCK_ID);
        when(stock.getSymbol()).thenReturn("INFY");

        when(stockRepository.findAllById(
            anyIterable()
        )).thenReturn(List.of(stock));

    }

}
