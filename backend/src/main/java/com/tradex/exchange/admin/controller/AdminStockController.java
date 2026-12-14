package com.tradex.exchange.admin.controller;

import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tradex.exchange.admin.dto.AdminStockResponse;
import com.tradex.exchange.admin.dto.RegisterStockRequest;
import com.tradex.exchange.admin.dto.UpdateStockStatusRequest;
import com.tradex.exchange.admin.service.AdminStockService;
import com.tradex.exchange.stock.model.InstrumentSource;
import com.tradex.exchange.stock.model.StockStatus;

import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin/stocks")
@RequiredArgsConstructor
public class AdminStockController {

    private final AdminStockService stockService;


    // ==========================================
    // GET ALL REGISTERED STOCKS
    // ==========================================

    @GetMapping
    public Page<AdminStockResponse> getStocks(

        @RequestParam(required = false)
        String search,

        @RequestParam(required = false)
        StockStatus status,

        @RequestParam(required = false)
        InstrumentSource source,

        @RequestParam(defaultValue = "0")
        int page,

        @RequestParam(defaultValue = "20")
        int size

    ) {

        return stockService.getStocks(

            search,
            status,
            source,
            page,
            size

        );

    }


    // ==========================================
    // GET INDIVIDUAL STOCK
    // ==========================================

    @GetMapping("/{stockId}")
    public AdminStockResponse getStockById(

        @PathVariable Long stockId

    ) {

        return stockService.getStockById(stockId);

    }


    // ==========================================
    // REGISTER MARKET INSTRUMENT
    // ==========================================

    @PostMapping("/register")
    public AdminStockResponse registerInstrument(

        @Valid @RequestBody
        RegisterStockRequest request,

        Authentication authentication

    ) {

        return stockService.registerInstrument(
            authentication.getName(),
            request
        );

    }


    // ==========================================
    // UPDATE STOCK STATUS
    // ==========================================

    @PatchMapping("/{stockId}/status")
    public AdminStockResponse updateStatus(

        @PathVariable Long stockId,

        @Valid @RequestBody
        UpdateStockStatusRequest request,

        Authentication authentication

    ) {

        return stockService.updateStatus(
            authentication.getName(),
            stockId,
            request
        );

    }

}