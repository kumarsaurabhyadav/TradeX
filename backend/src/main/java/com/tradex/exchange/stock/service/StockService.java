package com.tradex.exchange.stock.service;

import java.util.List;
import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.stock.dto.CreateStockRequest;
import com.tradex.exchange.stock.dto.StockResponse;
import com.tradex.exchange.stock.dto.UpdateStockRequest;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.model.StockStatus;
import com.tradex.exchange.stock.repository.StockRepository;

@Service
@Transactional(readOnly = true)
public class StockService {

    private final StockRepository stockRepository;

    public StockService(StockRepository stockRepository) {

        this.stockRepository = stockRepository;
    }

    // Create legacy internal stock
    @Transactional
    public StockResponse createStock(CreateStockRequest request) {

        String symbol = normalizeSymbol(request.symbol());

        if (stockRepository.existsBySymbol(symbol)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Stock already exists: " + symbol
            );
        }

        Stock stock = new Stock();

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

        try {

            Stock savedStock =
                stockRepository.saveAndFlush(stock);

            return StockResponse.from(savedStock);

        } catch (DataIntegrityViolationException exception) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Stock could not be created due to a data conflict"
            );
        }
    }

    // Get all stocks
    public List<StockResponse> getAllStocks() {

        return stockRepository.findAll()
                .stream()
                .map(StockResponse::from)
                .toList();
    }

    // Get stock by symbol
    public StockResponse getStockBySymbol(String symbol) {

        return StockResponse.from(findStock(symbol));
    }

    // Get stocks by status
    public List<StockResponse> getStocksByStatus(
        StockStatus status
    ) {

        return stockRepository.findByStatus(status)
                .stream()
                .map(StockResponse::from)
                .toList();
    }

    // Update legacy internal stock
    @Transactional
    public StockResponse updateStock(
        String symbol,
        UpdateStockRequest request
    ) {

        Stock stock = findStock(symbol);

        // Protect external market instruments
        validateInternalStock(stock);

        stock.setCompanyName(
            request.companyName().trim()
        );

        Stock updatedStock =
            stockRepository.saveAndFlush(stock);

        return StockResponse.from(updatedStock);
    }

    // Update legacy internal stock status
    @Transactional
    public StockResponse updateStockStatus(
        String symbol,
        StockStatus status
    ) {

        Stock stock = findStock(symbol);

        // Protect external market instruments
        validateInternalStock(stock);

        stock.setStatus(status);

        Stock updatedStock =
            stockRepository.saveAndFlush(stock);

        return StockResponse.from(updatedStock);
    }

    // Soft delete legacy internal stock
    @Transactional
    public void deleteStock(String symbol) {

        Stock stock = findStock(symbol);

        // Protect external market instruments
        validateInternalStock(stock);

        stock.setStatus(StockStatus.INACTIVE);

        stockRepository.saveAndFlush(stock);
    }

    // Prevent modification of external market instruments
    // through legacy stock management APIs
    private void validateInternalStock(Stock stock) {

        if (stock.isMarketInstrument()) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Market instruments cannot be modified through legacy stock management"
            );
        }
    }

    // Find stock internally
    private Stock findStock(String symbol) {

        return stockRepository
                .findBySymbol(normalizeSymbol(symbol))
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Stock not found: " + symbol
                    )
                );
    }

    // Normalize symbol
    private String normalizeSymbol(String symbol) {

        return symbol.trim().toUpperCase(Locale.ROOT);
    }
}