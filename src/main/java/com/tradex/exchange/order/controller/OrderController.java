package com.tradex.exchange.order.controller;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.order.dto.PlaceOrderRequest;
import com.tradex.exchange.order.dto.OrderResponse;
import com.tradex.exchange.order.service.OrderService;

import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.repository.UserRepository;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;

    private final UserRepository userRepository;

    public OrderController(

        OrderService orderService,

        UserRepository userRepository

    ) {

        this.orderService = orderService;

        this.userRepository = userRepository;
    }


    // Place new order
    @PostMapping
    public OrderResponse placeOrder(

        @Valid @RequestBody PlaceOrderRequest request,

        Authentication authentication

    ) {

        Long userId =
            getAuthenticatedUserId(authentication);

        return orderService.placeOrder(
            userId,
            request
        );
    }


    // Get my order history
    @GetMapping
    public Page<OrderResponse> getMyOrders(

        @RequestParam(defaultValue = "0") int page,

        @RequestParam(defaultValue = "20") int size,

        Authentication authentication

    ) {

        if (page < 0 || size < 1 || size > 100) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid pagination parameters"
            );
        }

        Long userId =
            getAuthenticatedUserId(authentication);

        return orderService.getMyOrders(

            userId,

            PageRequest.of(page, size)
        );
    }


    // Get individual order
    @GetMapping("/{orderId}")
    public OrderResponse getOrderById(

        @PathVariable Long orderId,

        Authentication authentication

    ) {

        Long userId =
            getAuthenticatedUserId(authentication);

        return orderService.getOrderById(
            userId,
            orderId
        );
    }


    // Cancel order
    @PostMapping("/{orderId}/cancel")
    public OrderResponse cancelOrder(

        @PathVariable Long orderId,

        Authentication authentication

    ) {

        Long userId =
            getAuthenticatedUserId(authentication);

        return orderService.cancelOrder(
            userId,
            orderId
        );
    }


    // Extract authenticated user ID
    private Long getAuthenticatedUserId(
        Authentication authentication
    ) {

        String email = authentication.getName();

        User user = userRepository
            .findByEmail(email)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "User not found"
                )
            );

        return user.getId();
    }
}