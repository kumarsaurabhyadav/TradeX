package com.tradex.exchange.papertrading.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.papertrading.dto.PaperOrderResponse;
import com.tradex.exchange.papertrading.model.PaperOrder;
import com.tradex.exchange.papertrading.model.PaperOrderStatus;
import com.tradex.exchange.papertrading.repository.PaperOrderRepository;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.repository.StockRepository;

import lombok.RequiredArgsConstructor;


@Service
@RequiredArgsConstructor
public class PaperOrderCancellationService {

    private final PaperOrderRepository orderRepository;

    private final StockRepository stockRepository;

    private final PaperWalletSettlementService walletSettlementService;

    private final PaperPortfolioSettlementService portfolioSettlementService;

    private final PaperOrderLifecycleService lifecycleService;

    private final PaperTradingEventPublisher paperTradingEventPublisher;

    private final PaperAccountAccessService accountAccessService;


    // ==========================================
    // CANCEL PAPER ORDER
    // ==========================================

    @Transactional
    public PaperOrderResponse cancelOrder(

        Long userId,

        Long orderId

    ) {

        // ==========================================
        // LOAD AND LOCK USER ORDER
        // ==========================================

        PaperOrder order = orderRepository

            .findByIdAndUserIdForUpdate(

                orderId,

                userId
            )

            .orElseThrow(() ->
                new ResponseStatusException(

                    HttpStatus.NOT_FOUND,

                    "Paper order not found"
                )
            );


        return cancelLoadedOrder(order).response();

    }


    // ==========================================
    // ADMINISTRATIVE CANCELLATION
    // ==========================================

    @Transactional
    public PaperOrderCancellationResult cancelOrderByAdmin(

        Long orderId

    ) {

        PaperOrder order = orderRepository
            .findByIdForUpdate(orderId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Paper order not found"
                )
            );

        return cancelLoadedOrder(order);

    }


    private PaperOrderCancellationResult cancelLoadedOrder(

        PaperOrder order

    ) {

        accountAccessService.lockUserForUpdate(
            order.getUserId()
        );

        Stock stock = stockRepository
            .findById(order.getStockId())
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Stock instrument not found"
                )
            );


        // ==========================================
        // IDEMPOTENT CANCELLATION
        // ==========================================

        if (order.getStatus() == PaperOrderStatus.CANCELLED) {

            // Already cancelled orders must not publish
            // duplicate cancellation events.

            return new PaperOrderCancellationResult(

                PaperOrderResponse.from(
                    order,
                    stock.getSymbol()
                ),

                false
            );
        }


        // ==========================================
        // VALIDATE CANCELLATION ELIGIBILITY
        // ==========================================

        if (!order.isLimitOrder() ||
            order.getStatus() != PaperOrderStatus.OPEN) {

            throw new ResponseStatusException(

                HttpStatus.CONFLICT,

                "Only OPEN limit orders can be cancelled"
            );
        }


        // ==========================================
        // LOCK USER WALLET
        // ==========================================

        walletSettlementService.lockWallet(
            order.getUserId()
        );


        // ==========================================
        // RELEASE RESERVED FUNDS OR SHARES
        // ==========================================

        if (order.isBuyOrder()) {

            walletSettlementService.releaseBuyFunds(

                order.getUserId(),

                order.getId(),

                order.getReservedAmount()
            );

        } else if (order.isSellOrder()) {

            portfolioSettlementService.releaseSellShares(

                order.getUserId(),

                order.getStockId(),

                order.getReservedQuantity()
            );

        } else {

            throw new ResponseStatusException(

                HttpStatus.CONFLICT,

                "Invalid order side"
            );
        }


        // ==========================================
        // MARK ORDER AS CANCELLED
        // ==========================================

        lifecycleService.markCancelled(order);


        PaperOrder savedOrder =
            orderRepository.saveAndFlush(order);


        // ==========================================
        // PUBLISH ORDER CANCELLED EVENT
        // ==========================================

        paperTradingEventPublisher.publishOrderCancelled(

            savedOrder.getUserId(),

            savedOrder.getId(),

            savedOrder.getStockId()
        );


        // ==========================================
        // RETURN ORDER RESPONSE
        // ==========================================

        return new PaperOrderCancellationResult(

            PaperOrderResponse.from(
                savedOrder,
                stock.getSymbol()
            ),

            true
        );

    }
}