package com.tradex.exchange.papertrading.service;

import java.math.BigDecimal;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.papertrading.model.PaperOrder;
import com.tradex.exchange.papertrading.model.PaperOrderStatus;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaperOrderLifecycleService {

    private final PaperOrderValidationService validationService;


    // ==========================================
    // OPEN LIMIT ORDER
    // ==========================================

    public void markOpen(PaperOrder order) {

        requireStatus(
            order,
            PaperOrderStatus.PENDING
        );

        if (!order.isLimitOrder()) {

            throw conflict(
                "Only limit orders can become OPEN"
            );
        }

        if (order.isBuyOrder()) {

            BigDecimal reservedAmount =
                validationService.calculateOrderValue(
                    order.getLimitPrice(),
                    order.getQuantity()
                );

            order.setReservedAmount(reservedAmount);

            order.setReservedQuantity(0L);

        } else if (order.isSellOrder()) {

            order.setReservedAmount(
                BigDecimal.ZERO
            );

            order.setReservedQuantity(
                order.getQuantity()
            );

        } else {

            throw conflict("Invalid order side");
        }

        order.setStatus(PaperOrderStatus.OPEN);
    }


    // ==========================================
    // COMPLETE ORDER EXECUTION
    // ==========================================

    public void markFilled(
        PaperOrder order,
        BigDecimal executionPrice
    ) {

        if (order == null) {

            throw conflict("Order is required");
        }

        if (order.isMarketOrder()) {

            requireStatus(
                order,
                PaperOrderStatus.PENDING
            );

        } else if (order.isLimitOrder()) {

            requireStatus(
                order,
                PaperOrderStatus.OPEN
            );

        } else {

            throw conflict("Invalid order type");
        }

        executionPrice =
            validationService.validatePrice(
                executionPrice
            );

        validateLimitCondition(
            order,
            executionPrice
        );

        order.setFilledQuantity(
            order.getQuantity()
        );

        order.setAverageExecutionPrice(
            executionPrice
        );

        clearReservations(order);

        order.setRejectionReason(null);

        order.setStatus(
            PaperOrderStatus.FILLED
        );
    }


    // ==========================================
    // CANCEL OPEN ORDER
    // ==========================================

    public void markCancelled(PaperOrder order) {

        requireStatus(
            order,
            PaperOrderStatus.OPEN
        );

        clearReservations(order);

        order.setStatus(
            PaperOrderStatus.CANCELLED
        );
    }


    // ==========================================
    // REJECT PENDING ORDER
    // ==========================================

    public void markRejected(
        PaperOrder order,
        String reason
    ) {

        requireStatus(
            order,
            PaperOrderStatus.PENDING
        );

        if (reason == null || reason.isBlank()) {

            throw new IllegalArgumentException(
                "Rejection reason is required"
            );
        }

        reason = reason.trim();

        if (reason.length() > 500) {

            reason = reason.substring(0, 500);
        }

        clearReservations(order);

        order.setRejectionReason(reason);

        order.setStatus(
            PaperOrderStatus.REJECTED
        );
    }


    // ==========================================
    // LIMIT EXECUTION CONDITION
    // ==========================================

    private void validateLimitCondition(
        PaperOrder order,
        BigDecimal executionPrice
    ) {

        if (!order.isLimitOrder()) {

            return;
        }

        BigDecimal limitPrice =
            order.getLimitPrice();

        if (limitPrice == null) {

            throw conflict(
                "Limit price is missing"
            );
        }

        if (order.isBuyOrder() &&
            executionPrice.compareTo(limitPrice) > 0) {

            throw conflict(
                "Execution price exceeds buy limit"
            );
        }

        if (order.isSellOrder() &&
            executionPrice.compareTo(limitPrice) < 0) {

            throw conflict(
                "Execution price is below sell limit"
            );
        }
    }


    private void clearReservations(
        PaperOrder order
    ) {

        order.setReservedAmount(
            BigDecimal.ZERO
        );

        order.setReservedQuantity(0L);
    }


    private void requireStatus(
        PaperOrder order,
        PaperOrderStatus expectedStatus
    ) {

        if (order == null ||
            order.getStatus() != expectedStatus) {

            throw conflict(
                "Invalid order state transition"
            );
        }
    }


    private ResponseStatusException conflict(
        String message
    ) {

        return new ResponseStatusException(
            HttpStatus.CONFLICT,
            message
        );
    }
}