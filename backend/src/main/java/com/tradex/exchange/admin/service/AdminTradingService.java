package com.tradex.exchange.admin.service;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.admin.dto.AdminPaperOrderResponse;
import com.tradex.exchange.admin.dto.AdminPaperTradeResponse;
import com.tradex.exchange.admin.dto.CancelPaperOrderRequest;
import com.tradex.exchange.admin.repository.AdminTradingRepository;
import com.tradex.exchange.papertrading.model.PaperOrder;
import com.tradex.exchange.papertrading.model.PaperOrderSide;
import com.tradex.exchange.papertrading.model.PaperOrderStatus;
import com.tradex.exchange.papertrading.model.PaperOrderType;
import com.tradex.exchange.papertrading.model.PaperTrade;
import com.tradex.exchange.papertrading.service.PaperOrderCancellationService;
import com.tradex.exchange.stock.repository.StockRepository;
import com.tradex.exchange.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminTradingService {

    private final AdminTradingRepository tradingRepository;

    private final UserRepository userRepository;

    private final StockRepository stockRepository;

    private final AdminIdentityService identityService;

    private final AdminAuditService auditService;

    private final PaperOrderCancellationService
        cancellationService;


    // ==========================================
    // GET PLATFORM ORDERS
    // ==========================================

    public Page<AdminPaperOrderResponse> getOrders(

        Long userId,
        Long stockId,
        PaperOrderStatus status,
        PaperOrderSide side,
        PaperOrderType orderType,
        int page,
        int size

    ) {

        validateOptionalId(userId, "User");
        validateOptionalId(stockId, "Stock");

        Pageable pageable =
            createPageable(page, size);

        Page<PaperOrder> orders =
            tradingRepository.findOrders(

                userId,
                stockId,
                status,
                side,
                orderType,
                pageable

            );

        Set<Long> userIds = orders.getContent()
            .stream()
            .map(PaperOrder::getUserId)
            .collect(Collectors.toSet());

        Set<Long> stockIds = orders.getContent()
            .stream()
            .map(PaperOrder::getStockId)
            .collect(Collectors.toSet());

        Map<Long, String> userEmails =
            loadUserEmails(userIds);

        Map<Long, String> stockSymbols =
            loadStockSymbols(stockIds);

        return orders.map(order ->

            AdminPaperOrderResponse.from(

                order,

                userEmails.get(order.getUserId()),

                stockSymbols.get(order.getStockId())

            )

        );

    }


    // ==========================================
    // GET ORDER DETAILS
    // ==========================================

    public AdminPaperOrderResponse getOrderById(
        Long orderId
    ) {

        validateRequiredId(orderId, "Order");

        PaperOrder order =
            tradingRepository.findOrderById(orderId)

                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Paper order not found"
                    )
                );

        return AdminPaperOrderResponse.from(

            order,

            loadUserEmails(
                Set.of(order.getUserId())
            ).get(order.getUserId()),

            loadStockSymbols(
                Set.of(order.getStockId())
            ).get(order.getStockId())

        );

    }


    // ==========================================
    // ADMINISTRATIVE ORDER CANCELLATION
    // ==========================================

    @Transactional
    public AdminPaperOrderResponse cancelOrder(

        String adminEmail,

        Long orderId,

        CancelPaperOrderRequest request

    ) {

        var admin =
            identityService.requireActiveAdmin(adminEmail);

        validateRequiredId(orderId, "Order");

        if (
            request == null ||
            request.reason() == null
        ) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Cancellation reason is required"
            );
        }

        String reason = request.reason().trim();

        if (
            reason.length() < 5 ||
            reason.length() > 500
        ) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid cancellation reason"
            );
        }

        var result =
            cancellationService.cancelOrderByAdmin(orderId);

        if (result.changed()) {

            auditService.recordAction(

                admin.getId(),

                "PAPER_ORDER_CANCELLED",

                "PAPER_ORDER",

                orderId,

                "OPEN",

                "CANCELLED",

                reason
            );

        }

        return AdminPaperOrderResponse.from(

            tradingRepository.findOrderById(orderId)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Paper order not found"
                    )
                ),

            loadUserEmails(
                Set.of(result.response().userId())
            ).get(result.response().userId()),

            loadStockSymbols(
                Set.of(result.response().stockId())
            ).get(result.response().stockId())

        );

    }


    // ==========================================
    // GET PLATFORM TRADES
    // ==========================================

    public Page<AdminPaperTradeResponse> getTrades(

        Long userId,
        Long stockId,
        PaperOrderSide side,
        int page,
        int size

    ) {

        validateOptionalId(userId, "User");
        validateOptionalId(stockId, "Stock");

        Pageable pageable =
            createPageable(page, size);

        Page<PaperTrade> trades =
            tradingRepository.findTrades(

                userId,
                stockId,
                side,
                pageable

            );

        Set<Long> userIds = trades.getContent()
            .stream()
            .map(PaperTrade::getUserId)
            .collect(Collectors.toSet());

        Set<Long> stockIds = trades.getContent()
            .stream()
            .map(PaperTrade::getStockId)
            .collect(Collectors.toSet());

        Map<Long, String> userEmails =
            loadUserEmails(userIds);

        Map<Long, String> stockSymbols =
            loadStockSymbols(stockIds);

        return trades.map(trade ->

            AdminPaperTradeResponse.from(

                trade,

                userEmails.get(trade.getUserId()),

                stockSymbols.get(trade.getStockId())

            )

        );

    }


    // ==========================================
    // GET TRADE DETAILS
    // ==========================================

    public AdminPaperTradeResponse getTradeById(
        Long tradeId
    ) {

        validateRequiredId(tradeId, "Trade");

        PaperTrade trade =
            tradingRepository.findTradeById(tradeId)

                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Paper trade not found"
                    )
                );

        return AdminPaperTradeResponse.from(

            trade,

            loadUserEmails(
                Set.of(trade.getUserId())
            ).get(trade.getUserId()),

            loadStockSymbols(
                Set.of(trade.getStockId())
            ).get(trade.getStockId())

        );

    }


    // ==========================================
    // BATCH LOAD USER EMAILS
    // ==========================================

    private Map<Long, String> loadUserEmails(
        Set<Long> userIds
    ) {

        Map<Long, String> result =
            new HashMap<>();

        if (userIds.isEmpty()) {
            return result;
        }

        userRepository.findAllById(userIds)

            .forEach(user ->

                result.put(
                    user.getId(),
                    user.getEmail()
                )

            );

        return result;

    }


    // ==========================================
    // BATCH LOAD STOCK SYMBOLS
    // ==========================================

    private Map<Long, String> loadStockSymbols(
        Set<Long> stockIds
    ) {

        Map<Long, String> result =
            new HashMap<>();

        if (stockIds.isEmpty()) {
            return result;
        }

        stockRepository.findAllById(stockIds)

            .forEach(stock ->

                result.put(
                    stock.getId(),
                    stock.getSymbol()
                )

            );

        return result;

    }


    // ==========================================
    // PAGINATION
    // ==========================================

    private Pageable createPageable(
        int page,
        int size
    ) {

        if (

            page < 0 ||
            size < 1 ||
            size > 100 ||
            (long) page * size > Integer.MAX_VALUE

        ) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid pagination parameters"
            );

        }

        return PageRequest.of(page, size);

    }


    private void validateOptionalId(
        Long id,
        String field
    ) {

        if (id != null && id <= 0) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid " + field + " ID"
            );

        }

    }


    private void validateRequiredId(
        Long id,
        String field
    ) {

        if (id == null || id <= 0) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid " + field + " ID"
            );

        }

    }

}