package com.tradex.exchange.papertrading.controller;

import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.papertrading.dto.PaperOrderResponse;
import com.tradex.exchange.papertrading.dto.PlacePaperOrderRequest;
import com.tradex.exchange.papertrading.model.PaperOrderStatus;
import com.tradex.exchange.papertrading.service.PaperOrderCancellationService;
import com.tradex.exchange.papertrading.service.PaperOrderHistoryService;
import com.tradex.exchange.papertrading.service.PaperTradingService;
import com.tradex.exchange.user.repository.UserRepository;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/paper-orders")
@RequiredArgsConstructor
public class PaperOrderController {

    private final PaperTradingService paperTradingService;

    private final PaperOrderHistoryService historyService;

    private final PaperOrderCancellationService cancellationService;

    private final UserRepository userRepository;


    // ==========================================
    // PLACE PAPER ORDER
    // ==========================================

    @PostMapping
    public PaperOrderResponse placeOrder(

        @Valid @RequestBody
        PlacePaperOrderRequest request,

        Authentication authentication

    ) {

        return paperTradingService.placeOrder(
            getUserId(authentication),
            request
        );
    }


    // ==========================================
    // GET MY ORDERS
    // ==========================================

    @GetMapping
    public Page<PaperOrderResponse> getMyOrders(

        Authentication authentication,

        @RequestParam(defaultValue = "0")
        int page,

        @RequestParam(defaultValue = "20")
        int size,

        @RequestParam(required = false)
        PaperOrderStatus status

    ) {

        return historyService.getMyOrders(

            getUserId(authentication),

            status,

            createPageRequest(page, size)
        );
    }


    // ==========================================
    // GET INDIVIDUAL ORDER
    // ==========================================

    @GetMapping("/{orderId}")
    public PaperOrderResponse getOrderById(

        @PathVariable Long orderId,

        Authentication authentication

    ) {

        return historyService.getOrderById(
            getUserId(authentication),
            orderId
        );
    }


    // ==========================================
    // CANCEL ORDER
    // ==========================================

    @PostMapping("/{orderId}/cancel")
    public PaperOrderResponse cancelOrder(

        @PathVariable Long orderId,

        Authentication authentication

    ) {

        return cancellationService.cancelOrder(
            getUserId(authentication),
            orderId
        );
    }


    // ==========================================
    // OPEN ORDER COUNT
    // ==========================================

    @GetMapping("/open/count")
    public Map<String, Long> getOpenOrderCount(

        Authentication authentication

    ) {

        long count = historyService.countOpenOrders(
            getUserId(authentication)
        );

        return Map.of(
            "openOrders",
            count
        );
    }


    // ==========================================
    // AUTHENTICATED USER
    // ==========================================

    private Long getUserId(
        Authentication authentication
    ) {

        if (authentication == null ||
            !authentication.isAuthenticated()) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Authentication required"
            );
        }

        return userRepository
            .findByEmail(authentication.getName())
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "User not found"
                )
            )
            .getId();
    }


    private PageRequest createPageRequest(

        int page,

        int size

    ) {

        if (page < 0 || size < 1 || size > 100) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid pagination parameters"
            );
        }

        return PageRequest.of(page, size);
    }
}