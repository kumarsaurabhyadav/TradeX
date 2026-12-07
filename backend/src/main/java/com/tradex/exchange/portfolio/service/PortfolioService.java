package com.tradex.exchange.portfolio.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.portfolio.dto.HoldingResponse;
import com.tradex.exchange.portfolio.dto.PortfolioResponse;
import com.tradex.exchange.portfolio.model.Holding;
import com.tradex.exchange.portfolio.repository.HoldingRepository;

import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.repository.StockRepository;

import com.tradex.exchange.user.repository.UserRepository;
import com.tradex.exchange.portfolio.dto.PortfolioSettlementResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PortfolioService {

    private final HoldingRepository holdingRepository;

    private final StockRepository stockRepository;

    private final UserRepository userRepository;


    // ==============================
    // GET COMPLETE PORTFOLIO
    // ==============================

    public PortfolioResponse getPortfolio(Long userId) {

        List<HoldingResponse> holdings =
            getHoldings(userId);

        BigDecimal totalInvestedValue =
            BigDecimal.ZERO.setScale(2);

        BigDecimal totalCurrentValue =
            BigDecimal.ZERO.setScale(2);

        for (HoldingResponse holding : holdings) {

            totalInvestedValue =
                totalInvestedValue.add(
                    holding.investedValue()
                );

            totalCurrentValue =
                totalCurrentValue.add(
                    holding.currentValue()
                );
        }

        BigDecimal totalProfitLoss =
            totalCurrentValue.subtract(
                totalInvestedValue
            );

        BigDecimal returnPercentage =
            BigDecimal.ZERO.setScale(2);

        if (totalInvestedValue.signum() > 0) {

            returnPercentage = totalProfitLoss
                .multiply(BigDecimal.valueOf(100))
                .divide(
                    totalInvestedValue,
                    2,
                    RoundingMode.HALF_UP
                );
        }

        return new PortfolioResponse(

            userId,

            holdings.size(),

            totalInvestedValue,

            totalCurrentValue,

            totalProfitLoss,

            returnPercentage,

            holdings
        );
    }


    // ==============================
    // GET ALL HOLDINGS
    // ==============================

    public List<HoldingResponse> getHoldings(
        Long userId
    ) {

        List<Holding> holdings = holdingRepository
            .findAllByUserIdOrderByIdAsc(userId)
            .stream()
            .filter(h -> h.getTotalQuantity() > 0)
            .toList();

        List<Long> stockIds = holdings.stream()
            .map(holding -> holding.getStockId())
            .distinct()
            .toList();

        Map<Long, Stock> stocks =
            stockRepository.findAllById(stockIds)
            .stream()
            .collect(
            Collectors.toMap(
                stock -> stock.getId(),
                Function.identity()
            )
        );

        return holdings.stream()
            .map(holding -> {

                Stock stock =
                    stocks.get(holding.getStockId());

                if (stock == null) {

                    throw new IllegalStateException(
                        "Holding references missing stock"
                    );
                }

                return HoldingResponse.from(
                    holding,
                    stock
                );
            })
            .toList();
    }


    // ==============================
    // GET INDIVIDUAL HOLDING
    // ==============================

    public HoldingResponse getHolding(

        Long userId,

        Long stockId

    ) {

        Holding holding = holdingRepository
            .findByUserIdAndStockId(userId, stockId)
            .filter(h -> h.getTotalQuantity() > 0)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Holding not found"
                )
            );

        return HoldingResponse.from(
            holding,
            getStock(stockId)
        );
    }


    // ==============================
    // CREDIT SHARES
    // Used during BUY settlement
    // ==============================

    @Transactional
    public void creditShares(

        Long userId,

        Long stockId,

        long quantity,

        BigDecimal executionPrice

    ) {

        validateQuantity(quantity);

        if (
            executionPrice == null ||
            executionPrice.signum() <= 0
        ) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Execution price must be positive"
            );
        }

        try {

            executionPrice = executionPrice.setScale(
                2,
                RoundingMode.UNNECESSARY
            );

        } catch (ArithmeticException exception) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid execution price precision"
            );
        }

        if (executionPrice.precision() > 14) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Execution price exceeds supported limit"
            );
        }

        lockUser(userId);

        getStock(stockId);

        Holding holding = holdingRepository
            .findForUpdate(userId, stockId)
            .orElseGet(() -> {

                Holding newHolding = new Holding();

                newHolding.setUserId(userId);

                newHolding.setStockId(stockId);

                return newHolding;
            });

        long oldQuantity =
            holding.getTotalQuantity();

        long newQuantity =
            Math.addExact(oldQuantity, quantity);

        BigDecimal oldInvestedValue =
            holding.getAverageBuyPrice()
                .multiply(
                    BigDecimal.valueOf(oldQuantity)
                );

        BigDecimal newInvestment =
            executionPrice.multiply(
                BigDecimal.valueOf(quantity)
            );

        BigDecimal newAveragePrice =
            oldInvestedValue
                .add(newInvestment)
                .divide(
                    BigDecimal.valueOf(newQuantity),
                    4,
                    RoundingMode.HALF_UP
                );

        holding.setAvailableQuantity(
            Math.addExact(
                holding.getAvailableQuantity(),
                quantity
            )
        );

        holding.setAverageBuyPrice(newAveragePrice);

        holdingRepository.save(holding);
    }


    // ==============================
    // RESERVE SHARES
    // Used during SELL order placement
    // ==============================

    @Transactional
    public void reserveShares(

        Long userId,

        Long stockId,

        long quantity

    ) {

        validateQuantity(quantity);

        lockUser(userId);

        Holding holding =
            getHoldingForUpdate(userId, stockId);

        if (holding.getAvailableQuantity() < quantity) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Insufficient available shares"
            );
        }

        holding.setAvailableQuantity(
            holding.getAvailableQuantity() - quantity
        );

        holding.setLockedQuantity(
            Math.addExact(
                holding.getLockedQuantity(),
                quantity
            )
        );

        holdingRepository.save(holding);
    }


    // ==============================
    // RELEASE SHARES
    // Used during SELL cancellation
    // ==============================

    @Transactional
    public void releaseShares(

        Long userId,

        Long stockId,

        long quantity

    ) {

        validateQuantity(quantity);

        lockUser(userId);

        Holding holding =
            getHoldingForUpdate(userId, stockId);

        if (holding.getLockedQuantity() < quantity) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Insufficient locked shares"
            );
        }

        holding.setLockedQuantity(
            holding.getLockedQuantity() - quantity
        );

        holding.setAvailableQuantity(
            Math.addExact(
                holding.getAvailableQuantity(),
                quantity
            )
        );

        holdingRepository.save(holding);
    }


    // ==============================
    // DEDUCT LOCKED SHARES
    // Used during SELL settlement
    // ==============================

    @Transactional
    public void deductLockedShares(

        Long userId,

        Long stockId,

        long quantity

    ) {

        validateQuantity(quantity);

        lockUser(userId);

        Holding holding =
            getHoldingForUpdate(userId, stockId);

        if (holding.getLockedQuantity() < quantity) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Insufficient locked shares"
            );
        }

        holding.setLockedQuantity(
            holding.getLockedQuantity() - quantity
        );

        if (holding.getTotalQuantity() == 0) {

            holding.setAverageBuyPrice(
                BigDecimal.ZERO
            );
        }

        holdingRepository.save(holding);
    }

// ==============================
// ATOMIC PORTFOLIO SETTLEMENT
// ==============================

@Transactional
public PortfolioSettlementResponse settleTrade(

    Long buyerId,

    Long sellerId,

    Long stockId,

    long executionQuantity,

    BigDecimal executionPrice

) {

    // ==============================
    // 1. VALIDATE TRADE DETAILS
    // ==============================

    if (
        buyerId == null ||
        sellerId == null ||
        stockId == null
    ) {

        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Buyer, seller and stock are required"
        );
    }

    if (buyerId.equals(sellerId)) {

        throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Self-trading is not allowed"
        );
    }

    validateQuantity(executionQuantity);

    if (
        executionPrice == null ||
        executionPrice.signum() <= 0
    ) {

        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Execution price must be positive"
        );
    }

    try {

        executionPrice = executionPrice.setScale(
            2,
            RoundingMode.UNNECESSARY
        );

    } catch (ArithmeticException exception) {

        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Invalid execution price precision"
        );
    }

    if (executionPrice.precision() > 14) {

        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Execution price exceeds supported limit"
        );
    }


    // ==============================
    // 2. DETERMINISTIC USER LOCKING
    // ==============================

    Long firstUserId =
        Math.min(buyerId, sellerId);

    Long secondUserId =
        Math.max(buyerId, sellerId);

    lockUser(firstUserId);

    lockUser(secondUserId);


    // ==============================
    // 3. VALIDATE STOCK
    // ==============================

    getStock(stockId);


    // ==============================
    // 4. DEDUCT SELLER SHARES
    // ==============================

    deductLockedShares(
        sellerId,
        stockId,
        executionQuantity
    );


    // ==============================
    // 5. CREDIT BUYER SHARES
    // ==============================

    creditShares(
        buyerId,
        stockId,
        executionQuantity,
        executionPrice
    );


    // ==============================
    // 6. FLUSH DATABASE CHANGES
    // ==============================

    holdingRepository.flush();


    // ==============================
    // 7. FETCH UPDATED HOLDINGS
    // ==============================

    Holding buyerHolding =
        getHoldingForUpdate(
            buyerId,
            stockId
        );

    Holding sellerHolding =
        getHoldingForUpdate(
            sellerId,
            stockId
        );


    // ==============================
    // 8. RETURN SETTLEMENT RESPONSE
    // ==============================

    return new PortfolioSettlementResponse(

        stockId,

        buyerId,

        sellerId,

        executionQuantity,

        executionPrice,

        buyerHolding.getId(),

        sellerHolding.getId(),

        buyerHolding.getAvailableQuantity(),

        buyerHolding.getLockedQuantity(),

        buyerHolding.getTotalQuantity(),

        buyerHolding.getAverageBuyPrice(),

        sellerHolding.getAvailableQuantity(),

        sellerHolding.getLockedQuantity(),

        sellerHolding.getTotalQuantity(),

        sellerHolding.getAverageBuyPrice()
    );
}

    // ==============================
    // HELPER METHODS
    // ==============================

    private Holding getHoldingForUpdate(

        Long userId,

        Long stockId

    ) {

        return holdingRepository
            .findForUpdate(userId, stockId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No shares available for this stock"
                )
            );
    }


    private Stock getStock(Long stockId) {

        return stockRepository.findById(stockId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Stock not found"
                )
            );
    }


    private void lockUser(Long userId) {

        userRepository.findByIdForUpdate(userId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "User not found"
                )
            );
    }


    private void validateQuantity(long quantity) {

        if (quantity <= 0) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Quantity must be greater than zero"
            );
        }
    }
}
