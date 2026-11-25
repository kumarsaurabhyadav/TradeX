package com.tradex.exchange.stock.service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.stock.dto.CreateStockRequest;
import com.tradex.exchange.stock.dto.UpdateStockRequest;
import com.tradex.exchange.stock.dto.StockResponse;

import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.model.StockStatus;

@Service
public class StockService {

    private final Map<String, Stock> stocks =
            new ConcurrentHashMap<>();

    private final AtomicLong idGenerator =
            new AtomicLong(1);

    // Create stock
    public StockResponse createStock(CreateStockRequest request) {

        String symbol = request.symbol()
                .trim()
                .toUpperCase(Locale.ROOT);

        Instant now = Instant.now();

        Stock stock = new Stock();

        stock.setId(idGenerator.getAndIncrement());
        stock.setSymbol(symbol);
        stock.setCompanyName(request.companyName().trim());
        stock.setCurrentPrice(request.currentPrice());

        stock.setPreviousClose(
            request.previousClose() != null
                ? request.previousClose()
                : request.currentPrice()
        );

        stock.setTotalVolume(0L);
        stock.setStatus(StockStatus.ACTIVE);
        stock.setCreatedAt(now);
        stock.setUpdatedAt(now);

        if (stocks.putIfAbsent(symbol, stock) != null) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Stock already exists: " + symbol
            );
        }

        return StockResponse.from(stock);
    }

    // Get all stocks
    public List<StockResponse> getAllStocks() {

        return stocks.values()
                .stream()
                .map(StockResponse::from)
                .toList();
    }

    // Internal method to find stock
    private Stock findStock(String symbol) {

        Stock stock = stocks.get(
            symbol.trim().toUpperCase(Locale.ROOT)
        );

        if (stock == null) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Stock not found: " + symbol
            );
        }

        return stock;
    }

    // Get stock by symbol
    public StockResponse getStockBySymbol(String symbol) {

        return StockResponse.from(findStock(symbol));
    }

    // Update stock
    public StockResponse updateStock(
        String symbol,
        UpdateStockRequest request
    ) {

        Stock stock = findStock(symbol);

        synchronized (stock) {

            stock.setCompanyName(request.companyName().trim());
            stock.setUpdatedAt(Instant.now());

            return StockResponse.from(stock);
        }
    }

    // Update trading status
    public StockResponse updateStockStatus(
        String symbol,
        StockStatus status
    ) {

        Stock stock = findStock(symbol);

        synchronized (stock) {

            stock.setStatus(status);
            stock.setUpdatedAt(Instant.now());

            return StockResponse.from(stock);
        }
    }

    // Soft delete
    public void deleteStock(String symbol) {

        updateStockStatus(symbol, StockStatus.INACTIVE);
    }
}