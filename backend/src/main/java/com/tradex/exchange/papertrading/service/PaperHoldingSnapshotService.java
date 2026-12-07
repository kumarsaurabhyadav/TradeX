package com.tradex.exchange.papertrading.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tradex.exchange.portfolio.model.Holding;
import com.tradex.exchange.portfolio.repository.HoldingRepository;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.repository.StockRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaperHoldingSnapshotService {

    private final HoldingRepository holdingRepository;

    private final StockRepository stockRepository;


    @Transactional(readOnly = true)
    public List<HoldingSnapshot> getHoldings(Long userId) {

        List<Holding> holdings = holdingRepository
            .findAllByUserIdOrderByIdAsc(userId)
            .stream()
            .filter(holding -> holding.getTotalQuantity() > 0)
            .toList();

        if (holdings.isEmpty()) {
            return List.of();
        }

        List<Long> stockIds = holdings.stream()
            .map(Holding::getStockId)
            .distinct()
            .toList();

        Map<Long, Stock> stockMap = stockRepository
            .findAllById(stockIds)
            .stream()
            .collect(Collectors.toMap(
                Stock::getId,
                Function.identity()
            ));

        return holdings.stream()

            .map(holding -> {

                Stock stock = stockMap.get(
                    holding.getStockId()
                );

                if (stock == null) {

                    throw new IllegalStateException(
                        "Stock missing for holding: "
                            + holding.getId()
                    );
                }

                if (!stock.isMarketInstrument()) {
                    return null;
                }

                return new HoldingSnapshot(

                    holding.getId(),

                    stock.getId(),

                    stock.getSymbol(),

                    stock.getCompanyName(),

                    stock.getExchange(),

                    stock.getSymbolToken(),

                    holding.getAvailableQuantity(),

                    holding.getLockedQuantity(),

                    holding.getTotalQuantity(),

                    holding.getAverageBuyPrice(),

                    holding.getInvestedValue()
                        .setScale(
                            2,
                            RoundingMode.HALF_UP
                        )
                );

            })

            .filter(snapshot -> snapshot != null)

            .toList();
    }


    public record HoldingSnapshot(

        Long holdingId,

        Long stockId,

        String symbol,

        String companyName,

        String exchange,

        String symbolToken,

        long availableQuantity,

        long lockedQuantity,

        long totalQuantity,

        BigDecimal averageBuyPrice,

        BigDecimal investedValue

    ) {
    }
}