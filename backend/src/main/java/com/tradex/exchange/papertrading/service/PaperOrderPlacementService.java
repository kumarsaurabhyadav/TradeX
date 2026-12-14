package com.tradex.exchange.papertrading.service;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.papertrading.dto.PlacePaperOrderRequest;
import com.tradex.exchange.papertrading.model.PaperExecutionQuote;
import com.tradex.exchange.papertrading.model.PaperOrder;
import com.tradex.exchange.papertrading.model.PaperOrderStatus;
import com.tradex.exchange.papertrading.model.PaperOrderType;
import com.tradex.exchange.papertrading.repository.PaperOrderRepository;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.repository.StockRepository;

import lombok.RequiredArgsConstructor;


@Service
@RequiredArgsConstructor
public class PaperOrderPlacementService {

    private final PaperOrderRepository orderRepository;

    private final StockRepository stockRepository;

    private final PaperOrderValidationService validationService;

    private final PaperWalletSettlementService walletSettlementService;

    private final PaperPortfolioSettlementService portfolioSettlementService;

    private final PaperOrderLifecycleService lifecycleService;

    private final PaperExecutionService executionService;

    private final MarketSessionService marketSessionService;

    private final PaperTradingEventPublisher paperTradingEventPublisher;

    private final PaperAccountAccessService accountAccessService;


    // ==========================================
    // PLACE PAPER ORDER
    // ==========================================

    @Transactional
    public PaperOrder placeOrder(

        Long userId,

        Long stockId,

        PlacePaperOrderRequest request,

        PaperExecutionQuote quote

    ) {

        validationService.validateRequest(request);

        accountAccessService.requireActiveTraderForUpdate(userId);

        // Serialize new order creation for this user.

        walletSettlementService.lockWallet(userId);


        // ==========================================
        // IDEMPOTENCY CHECK
        // ==========================================

        Optional<PaperOrder> existingOrder =
            orderRepository.findByUserIdAndClientOrderId(

                userId,

                request.clientOrderId()
            );


        if (existingOrder.isPresent()) {

            PaperOrder existing = existingOrder.get();

            validateExistingOrder(
                existing,
                stockId,
                request
            );

            // Duplicate requests must not publish new events.

            return existing;
        }


        // ==========================================
        // VALIDATE STOCK INSTRUMENT
        // ==========================================

        Stock stock = stockRepository
            .findById(stockId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Stock instrument not found"
                )
            );


        validationService.validateInstrument(stock);


        if (!stock.getSymbol().equals(
                validationService.normalizeSymbol(
                    request.symbol()
                )
            )) {

            throw conflict(
                "Order instrument identity mismatch"
            );
        }


        // ==========================================
        // VALIDATE MARKET SESSION
        // ==========================================

        if (request.orderType() == PaperOrderType.MARKET) {

            marketSessionService.validateMarketSession();
        }


        // ==========================================
        // CREATE PAPER ORDER
        // ==========================================

        PaperOrder order = new PaperOrder();

        order.setUserId(userId);

        order.setStockId(stockId);

        order.setClientOrderId(
            request.clientOrderId()
        );

        order.setSide(request.side());

        order.setOrderType(request.orderType());

        order.setQuantity(request.quantity());

        order.setStatus(PaperOrderStatus.PENDING);

        order.setFilledQuantity(0L);

        order.setReservedAmount(BigDecimal.ZERO);

        order.setReservedQuantity(0L);


        if (request.limitPrice() != null) {

            order.setLimitPrice(
                validationService.validatePrice(
                    request.limitPrice()
                )
            );
        }


        order = orderRepository.saveAndFlush(order);


        // ==========================================
        // MARKET ORDER EXECUTION
        // ==========================================

        if (order.isMarketOrder()) {

            // ORDER_EXECUTED event will be published
            // by PaperExecutionService.

            return executionService.executeOrder(

                order.getId(),

                quote
            );
        }


        // ==========================================
        // LIMIT ORDER RESERVATION
        // ==========================================

        reserveLimitOrder(order);


        // Mark LIMIT order as OPEN.

        lifecycleService.markOpen(order);


        // Save the successfully opened order.

        PaperOrder savedOrder =
            orderRepository.saveAndFlush(order);


        // ==========================================
        // PUBLISH ORDER PLACED EVENT
        // ==========================================

        paperTradingEventPublisher.publishOrderPlaced(

            savedOrder.getUserId(),

            savedOrder.getId(),

            savedOrder.getStockId()
        );


        return savedOrder;
    }


    // ==========================================
    // RESERVE LIMIT ORDER FUNDS OR SHARES
    // ==========================================

    private void reserveLimitOrder(
        PaperOrder order
    ) {

        if (order.isBuyOrder()) {

            BigDecimal reservedAmount =
                validationService.calculateOrderValue(

                    order.getLimitPrice(),

                    order.getQuantity()
                );


            walletSettlementService.reserveBuyFunds(

                order.getUserId(),

                order.getId(),

                reservedAmount
            );

        } else if (order.isSellOrder()) {

            portfolioSettlementService.reserveSellShares(

                order.getUserId(),

                order.getStockId(),

                order.getQuantity()
            );

        } else {

            throw conflict("Invalid order side");
        }
    }


    // ==========================================
    // VALIDATE EXISTING ORDER
    // ==========================================

    public void validateExistingOrder(

        PaperOrder existing,

        Long stockId,

        PlacePaperOrderRequest request

    ) {

        boolean sameRequest =

            Objects.equals(
                existing.getStockId(),
                stockId
            )

            && existing.getSide() == request.side()

            && existing.getOrderType() == request.orderType()

            && existing.getQuantity() == request.quantity()

            && samePrice(
                existing.getLimitPrice(),
                request.limitPrice()
            );


        if (!sameRequest) {

            throw conflict(
                "Client order ID already belongs to a different order"
            );
        }
    }


    // ==========================================
    // COMPARE ORDER PRICES
    // ==========================================

    private boolean samePrice(

        BigDecimal first,

        BigDecimal second

    ) {

        if (first == null || second == null) {

            return first == null && second == null;
        }

        return first.compareTo(second) == 0;
    }


    // ==========================================
    // CONFLICT EXCEPTION
    // ==========================================

    private ResponseStatusException conflict(
        String message
    ) {

        return new ResponseStatusException(
            HttpStatus.CONFLICT,
            message
        );
    }
}