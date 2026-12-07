package com.tradex.exchange.order.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.ledger.service.LedgerService;
import com.tradex.exchange.matching.service.ExchangeTransactionLock;
import com.tradex.exchange.matching.service.OrderMatchingCoordinator;
import com.tradex.exchange.order.dto.OrderResponse;
import com.tradex.exchange.order.dto.PlaceOrderRequest;
import com.tradex.exchange.order.model.Order;
import com.tradex.exchange.order.model.OrderSide;
import com.tradex.exchange.order.model.OrderStatus;
import com.tradex.exchange.order.model.OrderType;
import com.tradex.exchange.order.repository.OrderRepository;
import com.tradex.exchange.portfolio.service.PortfolioService;
import com.tradex.exchange.realtime.event.ExchangeUpdateEvent;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.model.StockStatus;
import com.tradex.exchange.stock.repository.StockRepository;
import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.model.UserRole;
import com.tradex.exchange.user.model.UserStatus;
import com.tradex.exchange.user.repository.UserRepository;
import com.tradex.exchange.wallet.dto.WalletResponse;
import com.tradex.exchange.wallet.service.WalletService;

@Service
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepository;

    private final StockRepository stockRepository;

    private final UserRepository userRepository;

    private final WalletService walletService;

    private final LedgerService ledgerService;

    private final PortfolioService portfolioService;

    private final OrderMatchingCoordinator orderMatchingCoordinator;

    private final ExchangeTransactionLock exchangeTransactionLock;

    private final ApplicationEventPublisher eventPublisher;

    public OrderService(
            OrderRepository orderRepository,
            StockRepository stockRepository,
            UserRepository userRepository,
            WalletService walletService,
            LedgerService ledgerService,
            PortfolioService portfolioService,
            OrderMatchingCoordinator orderMatchingCoordinator,
            ExchangeTransactionLock exchangeTransactionLock,
            ApplicationEventPublisher eventPublisher
    ) {

        this.orderRepository = orderRepository;

        this.stockRepository = stockRepository;

        this.userRepository = userRepository;

        this.walletService = walletService;

        this.ledgerService = ledgerService;

        this.portfolioService = portfolioService;

        this.orderMatchingCoordinator
                = orderMatchingCoordinator;

        this.exchangeTransactionLock
                = exchangeTransactionLock;

        this.eventPublisher = eventPublisher;
    }

    // ==============================
    // PLACE BUY OR SELL ORDER
    // ==============================
    @Transactional
    public OrderResponse placeOrder(
            Long userId,
            PlaceOrderRequest request
    ) {

        exchangeTransactionLock.acquire();

        validateTraderForUpdate(userId);

        String clientOrderId
                = request.clientOrderId().trim();

        String symbol = request.symbol()
                .trim()
                .toUpperCase(Locale.ROOT);

        Optional<Order> existingOrder
                = orderRepository.findByUserIdAndClientOrderId(
                        userId,
                        clientOrderId
                );

        Stock stock = stockRepository
                .findBySymbol(symbol)
                .orElseThrow(()
                        -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Stock not found"
                        )
                );
        if (stock.isMarketInstrument()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Market instruments require the paper trading engine"
            );

        }

        BigDecimal price
                = validatePrice(request.price());

        if (request.quantity() == null|| request.quantity() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Quantity must be greater than zero"
            );
        }

        // Idempotency check
        if (existingOrder.isPresent()) {

            Order order = existingOrder.get();

            validateDuplicateRequest(
                    order,
                    request,
                    stock.getId(),
                    price
            );

            return OrderResponse.from(order);
        }

        validateOrderType(request);

        if (stock.getStatus() != StockStatus.ACTIVE) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Stock is not available for trading"
            );
        }

        BigDecimal totalAmount = price.multiply(
                BigDecimal.valueOf(request.quantity())
        );

        if (totalAmount.precision() > 19) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Order amount exceeds supported limit"
            );
        }

        // Create order
        Order order = new Order();

        order.setUserId(userId);

        order.setStockId(stock.getId());

        order.setClientOrderId(clientOrderId);

        order.setSide(request.side());

        order.setOrderType(request.orderType());

        order.setPrice(price);

        order.setQuantity(request.quantity());

        order.setFilledQuantity(0L);

        order.setStatus(OrderStatus.PENDING);

        Order savedOrder
                = orderRepository.saveAndFlush(order);

        // Reserve required assets
        reserveOrderAssets(
                savedOrder,
                totalAmount
        );

        savedOrder.setStatus(OrderStatus.OPEN);

        Order openOrder
                = orderRepository.saveAndFlush(savedOrder);

// Automatically match the incoming order.
        orderMatchingCoordinator.matchIncomingOrder(
                openOrder
        );

// Return the updated order after matching.
        Order updatedOrder = orderRepository
                .findById(openOrder.getId())
                .orElseThrow(()
                        -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Order not found"
                        )
                );

        eventPublisher.publishEvent(
                new ExchangeUpdateEvent(
                        updatedOrder.getStockId(),
                        Set.of(updatedOrder.getUserId()),
                        Set.of(updatedOrder.getId()),
                        false
                )
        );

        return OrderResponse.from(updatedOrder);

    }

    // ==============================
    // RESERVE ORDER ASSETS
    // ==============================
    private void reserveOrderAssets(
            Order order,
            BigDecimal totalAmount
    ) {

        if (order.getSide() == OrderSide.BUY) {

            reserveBuyOrderFunds(
                    order,
                    totalAmount
            );

        } else if (order.getSide() == OrderSide.SELL) {

            reserveSellOrderShares(order);

        } else {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported order side"
            );
        }
    }

    // ==============================
    // RESERVE BUY ORDER FUNDS
    // ==============================
    private void reserveBuyOrderFunds(
            Order order,
            BigDecimal totalAmount
    ) {

        WalletResponse wallet
                = walletService.reserveFunds(
                        order.getUserId(),
                        totalAmount
                );

        ledgerService.recordFundReservation(
                wallet.walletId(),
                totalAmount,
                "ORDER_RESERVATION:" + order.getId()
        );
    }

    // ==============================
    // RESERVE SELL ORDER SHARES
    // ==============================
    private void reserveSellOrderShares(
            Order order
    ) {

        portfolioService.reserveShares(
                order.getUserId(),
                order.getStockId(),
                order.getQuantity()
        );
    }

    // ==============================
    // GET ALL MY ORDERS
    // ==============================
    public Page<OrderResponse> getMyOrders(
            Long userId,
            Pageable pageable
    ) {

        return orderRepository
                .findByUserIdOrderByCreatedAtDescIdDesc(
                        userId,
                        pageable
                )
                .map(OrderResponse::from);
    }

    // ==============================
    // GET ORDER BY ID
    // ==============================
    public OrderResponse getOrderById(
            Long userId,
            Long orderId
    ) {

        Order order = orderRepository
                .findByIdAndUserId(orderId, userId)
                .orElseThrow(()
                        -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Order not found"
                        )
                );

        return OrderResponse.from(order);
    }

    // ==============================
// CANCEL BUY OR SELL ORDER
// ==============================
    @Transactional
    public OrderResponse cancelOrder(
            Long userId,
            Long orderId
    ) {

        exchangeTransactionLock.acquire();

        validateTraderForUpdate(userId);

        Order order = orderRepository
                .findByIdAndUserIdForUpdate(
                        orderId,
                        userId
                )
                .orElseThrow(()
                        -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Order not found"
                        )
                );

        // Idempotent cancellation
        if (order.getStatus() == OrderStatus.CANCELLED) {

            return OrderResponse.from(order);
        }

        if (order.getStatus() != OrderStatus.OPEN
                && order.getStatus() != OrderStatus.PARTIALLY_FILLED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Order cannot be cancelled"
            );
        }

        // Release remaining reserved assets
        releaseOrderAssets(order);

        order.setStatus(OrderStatus.CANCELLED);

        Order cancelledOrder
                = orderRepository.saveAndFlush(order);

        // Publish real-time cancellation update.
        eventPublisher.publishEvent(
                new ExchangeUpdateEvent(
                        cancelledOrder.getStockId(),
                        Set.of(cancelledOrder.getUserId()),
                        Set.of(cancelledOrder.getId()),
                        false
                )
        );

        return OrderResponse.from(cancelledOrder);
    }

    // ==============================
    // RELEASE ORDER ASSETS
    // ==============================
    private void releaseOrderAssets(Order order) {

        if (order.getRemainingQuantity() <= 0) {

            return;
        }

        if (order.getSide() == OrderSide.BUY) {

            releaseBuyOrderFunds(order);

        } else if (order.getSide() == OrderSide.SELL) {

            releaseSellOrderShares(order);

        } else {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Unsupported order side"
            );
        }
    }

    // ==============================
    // RELEASE BUY ORDER FUNDS
    // ==============================
    private void releaseBuyOrderFunds(Order order) {

        BigDecimal remainingAmount
                = order.getRemainingOrderValue();

        WalletResponse wallet
                = walletService.releaseFunds(
                        order.getUserId(),
                        remainingAmount
                );

        ledgerService.recordFundRelease(
                wallet.walletId(),
                remainingAmount,
                "ORDER_CANCELLATION:" + order.getId()
        );
    }

    // ==============================
    // RELEASE SELL ORDER SHARES
    // ==============================
    private void releaseSellOrderShares(Order order) {

        portfolioService.releaseShares(
                order.getUserId(),
                order.getStockId(),
                order.getRemainingQuantity()
        );
    }

    // ==============================
    // VALIDATE TRADER
    // ==============================
    private void validateTraderForUpdate(Long userId) {

        User user = userRepository
                .findByIdForUpdate(userId)
                .orElseThrow(()
                        -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found"
                        )
                );

        if (user.getRole() != UserRole.TRADER) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only traders can manage orders"
            );
        }

        if (user.getStatus() != UserStatus.ACTIVE) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Trader account is not active"
            );
        }
    }

    // ==============================
    // VALIDATE ORDER TYPE
    // ==============================
    private void validateOrderType(
            PlaceOrderRequest request
    ) {

        if (request.side() != OrderSide.BUY
                && request.side() != OrderSide.SELL) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid order side"
            );
        }

        if (request.orderType() != OrderType.LIMIT) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only LIMIT orders are currently supported"
            );
        }
    }

    // ==============================
    // VALIDATE PRICE
    // ==============================
    private BigDecimal validatePrice(BigDecimal price) {

        if (price == null
                || price.compareTo(BigDecimal.ZERO) <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Price must be greater than zero"
            );
        }

        try {

            BigDecimal normalizedPrice
                    = price.setScale(
                            2,
                            RoundingMode.UNNECESSARY
                    );

            if (normalizedPrice.precision() > 14) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Price exceeds supported limit"
                );
            }

            return normalizedPrice;

        } catch (ArithmeticException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Price cannot have more than two decimal places"
            );
        }
    }

    // ==============================
    // VALIDATE IDEMPOTENCY
    // ==============================
    private void validateDuplicateRequest(
            Order order,
            PlaceOrderRequest request,
            Long stockId,
            BigDecimal price
    ) {

        boolean sameRequest
                = order.getStockId().equals(stockId)
                && order.getSide() == request.side()
                && order.getOrderType() == request.orderType()
                && order.getPrice().compareTo(price) == 0
                && order.getQuantity().equals(request.quantity());

        if (!sameRequest) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Client order ID already used with different order details"
            );
        }
    }
}
