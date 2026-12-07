package com.tradex.exchange.papertrading.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.papertrading.config.PaperTradingConfig;
import com.tradex.exchange.papertrading.dto.PlacePaperOrderRequest;
import com.tradex.exchange.papertrading.model.PaperOrderType;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.model.StockStatus;

@Service
public class PaperOrderValidationService {

    public void validateRequest(
        PlacePaperOrderRequest request
    ) {

        if (request == null) {

            throw badRequest(
                "Order request is required"
            );
        }

        validateClientOrderId(
            request.clientOrderId()
        );

        normalizeSymbol(
            request.symbol()
        );

        if (request.side() == null) {

            throw badRequest(
                "Order side is required"
            );
        }

        if (request.orderType() == null) {

            throw badRequest(
                "Order type is required"
            );
        }

        validateQuantity(
            request.quantity()
        );

        validateOrderPrice(
            request.orderType(),
            request.limitPrice()
        );
    }


    public void validateClientOrderId(
        String clientOrderId
    ) {

        if (clientOrderId == null ||
            clientOrderId.isBlank()) {

            throw badRequest(
                "Client order ID is required"
            );
        }

        if (clientOrderId.length() >
            PaperTradingConfig.MAX_CLIENT_ORDER_ID_LENGTH) {

            throw badRequest(
                "Client order ID exceeds maximum length"
            );
        }

        if (!clientOrderId.equals(clientOrderId.trim())) {

            throw badRequest(
                "Client order ID must not contain surrounding whitespace"
            );
        }
    }


    public String normalizeSymbol(
        String symbol
    ) {

        if (symbol == null || symbol.isBlank()) {

            throw badRequest(
                "Stock symbol is required"
            );
        }

        String normalized = symbol
            .trim()
            .toUpperCase(Locale.ROOT);

        if (normalized.endsWith("-EQ")) {

            normalized = normalized.substring(
                0,
                normalized.length() - 3
            );
        }

        if (normalized.isBlank() ||
            normalized.length() >
                PaperTradingConfig.MAX_SYMBOL_LENGTH ||
            !normalized.matches("^[A-Z0-9&-]+$")) {

            throw badRequest(
                "Invalid stock symbol"
            );
        }

        return normalized;
    }


    public void validateQuantity(Long quantity) {

        if (quantity == null || quantity <= 0) {

            throw badRequest(
                "Quantity must be greater than zero"
            );
        }

        if (quantity >
            PaperTradingConfig.MAX_ORDER_QUANTITY) {

            throw badRequest(
                "Quantity exceeds maximum order limit"
            );
        }
    }


    public void validateOrderPrice(
        PaperOrderType orderType,
        BigDecimal limitPrice
    ) {

        if (orderType == null) {

            throw badRequest(
                "Order type is required"
            );
        }

        if (orderType == PaperOrderType.MARKET) {

            if (limitPrice != null) {

                throw badRequest(
                    "Market orders cannot contain a limit price"
                );
            }

            return;
        }

        if (limitPrice == null) {

            throw badRequest(
                "Limit price is required for limit orders"
            );
        }

        validatePrice(limitPrice);
    }


    public BigDecimal validatePrice(
        BigDecimal price
    ) {

        if (price == null || price.signum() <= 0) {

            throw badRequest(
                "Price must be greater than zero"
            );
        }

        BigDecimal normalized;

        try {

            normalized = price.setScale(
                PaperTradingConfig.PRICE_SCALE,
                RoundingMode.UNNECESSARY
            );

        } catch (ArithmeticException exception) {

            throw badRequest(
                "Price supports a maximum of two decimal places"
            );
        }

        if (normalized.precision() > 19) {

            throw badRequest(
                "Price exceeds supported precision"
            );
        }

        return normalized;
    }


    public BigDecimal calculateOrderValue(
        BigDecimal price,
        long quantity
    ) {

        BigDecimal validatedPrice =
            validatePrice(price);

        validateQuantity(quantity);

        BigDecimal amount = validatedPrice.multiply(
            BigDecimal.valueOf(quantity)
        );

        if (amount.precision() > 19) {

            throw badRequest(
                "Order value exceeds supported monetary limit"
            );
        }

        return amount;
    }


    public void validateInstrument(Stock stock) {

        if (stock == null) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Stock instrument not found"
            );
        }

        if (!stock.isMarketInstrument()) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Paper trading requires a registered market instrument"
            );
        }

        if (stock.getStatus() != StockStatus.ACTIVE) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Market instrument is not active"
            );
        }
    }


    private ResponseStatusException badRequest(
        String message
    ) {

        return new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            message
        );
    }
}