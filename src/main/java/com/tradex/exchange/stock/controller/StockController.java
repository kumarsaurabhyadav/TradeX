package com.tradex.exchange.stock.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.tradex.exchange.stock.dto.CreateStockRequest;
import com.tradex.exchange.stock.dto.UpdateStockRequest;
import com.tradex.exchange.stock.dto.StockResponse;

import com.tradex.exchange.stock.model.StockStatus;
import com.tradex.exchange.stock.service.StockService;

@RestController
@RequestMapping("/api/v1/stocks")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {

        this.stockService = stockService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StockResponse createStock(
        @Valid @RequestBody CreateStockRequest request
    ) {

        return stockService.createStock(request);
    }

    @GetMapping
    public List<StockResponse> getAllStocks() {

        return stockService.getAllStocks();
    }

    @GetMapping("/{symbol}")
    public StockResponse getStockBySymbol(
        @PathVariable String symbol
    ) {

        return stockService.getStockBySymbol(symbol);
    }

    @PutMapping("/{symbol}")
    public StockResponse updateStock(
        @PathVariable String symbol,
        @Valid @RequestBody UpdateStockRequest request
    ) {

        return stockService.updateStock(symbol, request);
    }

    @PatchMapping("/{symbol}/status")
    public StockResponse updateStockStatus(
        @PathVariable String symbol,
        @RequestParam StockStatus status
    ) {

        return stockService.updateStockStatus(symbol, status);
    }

    @DeleteMapping("/{symbol}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteStock(
        @PathVariable String symbol
    ) {

        stockService.deleteStock(symbol);
    }

    @GetMapping("/status/{status}")
    public List<StockResponse> getStocksByStatus(
    @PathVariable StockStatus status
    ) {

    return stockService.getStocksByStatus(status);
}
}