package com.tradex.exchange.stock.service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.marketdata.model.InstrumentMaster;
import com.tradex.exchange.marketdata.service.InstrumentService;
import com.tradex.exchange.stock.model.InstrumentSource;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.model.StockStatus;
import com.tradex.exchange.stock.repository.StockRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class MarketInstrumentRegistrationService {

    private final StockRepository stockRepository;

    private final InstrumentService instrumentService;

    @Transactional(readOnly = true)
public Stock getRegisteredInstrument(String requestedSymbol) {

    if (requestedSymbol == null
            || requestedSymbol.isBlank()) {

        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Stock symbol is required"
        );
    }

    String symbol = normalizeSymbol(requestedSymbol);

    Stock stock = stockRepository
        .findBySymbol(symbol)
        .orElseThrow(() ->
            new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Market instrument is not registered: " + symbol
            )
        );

    if (!stock.isMarketInstrument()) {

        throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Market instrument is not registered: " + symbol
        );
    }

    return stock;
}


@Transactional(readOnly = true)
public List<Stock> getRegisteredInstruments() {

    return stockRepository
        .findByInstrumentSource(
            InstrumentSource.ANGEL_ONE
        )
        .stream()
        .sorted(
            Comparator.comparing(Stock::getSymbol)
        )
        .toList();
}


    @Transactional
    public Stock registerOrGet(String requestedSymbol) {

        InstrumentMaster instrument =
                instrumentService.resolve(requestedSymbol);

        validateInstrument(instrument);

        String symbol =
                normalizeSymbol(instrument.symbol());

        String exchange =
                instrument.exchange()
                    .trim()
                    .toUpperCase(Locale.ROOT);

        String symbolToken =
                instrument.token().trim();

        String tradingSymbol =
                instrument.symbol()
                    .trim()
                    .toUpperCase(Locale.ROOT);

        String companyName =
                resolveCompanyName(instrument, symbol);

        // Check existing provider identity

        Optional<Stock> existingInstrument =
                stockRepository.findByExchangeAndSymbolToken(
                    exchange,
                    symbolToken
                );

        if (existingInstrument.isPresent()) {

            return validateRegisteredStock(
                existingInstrument.get(),
                symbol,
                exchange,
                symbolToken,
                tradingSymbol
            );
        }

        // Check existing internal symbol

        Optional<Stock> existingSymbol =
                stockRepository.findBySymbol(symbol);

        if (existingSymbol.isPresent()) {

            return validateRegisteredStock(
                existingSymbol.get(),
                symbol,
                exchange,
                symbolToken,
                tradingSymbol
            );
        }

        // Atomic database insertion

        int inserted =
                stockRepository.insertMarketInstrumentIfAbsent(
                    symbol,
                    companyName,
                    exchange,
                    symbolToken,
                    tradingSymbol
                );

        // Another concurrent request may have inserted it

        Stock stock =
                stockRepository.findByExchangeAndSymbolToken(
                    exchange,
                    symbolToken
                )
                .orElseGet(() ->
                    stockRepository.findBySymbol(symbol)
                        .orElseThrow(() ->
                            new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Market instrument registration conflict: "
                                    + symbol
                            )
                        )
                );

        Stock validatedStock =
                validateRegisteredStock(
                    stock,
                    symbol,
                    exchange,
                    symbolToken,
                    tradingSymbol
                );

        if (inserted == 1) {

            log.info(
                "Market instrument registered: stockId={}, symbol={}, exchange={}, token={}",
                validatedStock.getId(),
                symbol,
                exchange,
                symbolToken
            );
        }

        return validatedStock;
    }


    @Transactional
    public Stock registerNew(String requestedSymbol) {

        InstrumentMaster instrument =
            instrumentService.resolve(requestedSymbol);

        validateInstrument(instrument);

        String symbol =
            normalizeSymbol(instrument.symbol());

        String exchange =
            instrument.exchange()
                .trim()
                .toUpperCase(Locale.ROOT);

        String symbolToken =
            instrument.token().trim();

        String tradingSymbol =
            instrument.symbol()
                .trim()
                .toUpperCase(Locale.ROOT);

        String companyName =
            resolveCompanyName(instrument, symbol);

        if (
            stockRepository.findByExchangeAndSymbolToken(
                exchange,
                symbolToken
            ).isPresent() ||
            stockRepository.findBySymbol(symbol).isPresent()
        ) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Market instrument is already registered: " + symbol
            );
        }

        int inserted =
            stockRepository.insertMarketInstrumentIfAbsent(
                symbol,
                companyName,
                exchange,
                symbolToken,
                tradingSymbol
            );

        if (inserted != 1) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Market instrument is already registered: " + symbol
            );
        }

        Stock stock =
            stockRepository.findByExchangeAndSymbolToken(
                exchange,
                symbolToken
            )
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Market instrument registration failed: " + symbol
                )
            );

        Stock validatedStock =
            validateRegisteredStock(
                stock,
                symbol,
                exchange,
                symbolToken,
                tradingSymbol
            );

        log.info(
            "Market instrument registered: stockId={}, symbol={}, exchange={}, token={}",
            validatedStock.getId(),
            symbol,
            exchange,
            symbolToken
        );

        return validatedStock;
    }

    private Stock validateRegisteredStock(
        Stock stock,
        String symbol,
        String exchange,
        String symbolToken,
        String tradingSymbol
    ) {

        if (!stock.isMarketInstrument()) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Symbol belongs to a legacy internal stock: "
                    + symbol
            );
        }

        boolean identityMatches =
                symbol.equals(stock.getSymbol())
                && exchange.equals(stock.getExchange())
                && symbolToken.equals(stock.getSymbolToken())
                && tradingSymbol.equals(stock.getTradingSymbol());

        if (!identityMatches) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Market instrument identity mismatch: "
                    + symbol
            );
        }

        if (stock.getStatus() != StockStatus.ACTIVE) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Market instrument is not active: "
                    + symbol
            );
        }

        return stock;
    }

    private void validateInstrument(
        InstrumentMaster instrument
    ) {

        if (instrument == null
                || instrument.exchange() == null
                || instrument.symbol() == null
                || instrument.token() == null
                || instrument.token().isBlank()) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid market instrument identity"
            );
        }

        if (!"NSE".equalsIgnoreCase(
                instrument.exchange().trim())) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Only NSE instruments are supported"
            );
        }

        String tradingSymbol =
                instrument.symbol()
                    .trim()
                    .toUpperCase(Locale.ROOT);

        if (!tradingSymbol.endsWith("-EQ")) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Only NSE equity instruments are supported"
            );
        }

        if (tradingSymbol.length() > 100
                || instrument.token().trim().length() > 50) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Market instrument identity exceeds allowed length"
            );
        }
    }

    private String normalizeSymbol(String tradingSymbol) {

        String symbol =
                tradingSymbol
                    .trim()
                    .toUpperCase(Locale.ROOT);

        if (symbol.endsWith("-EQ")) {

            symbol = symbol.substring(
                0,
                symbol.length() - 3
            );
        }

        if (symbol.isBlank() || symbol.length() > 20) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid stock symbol"
            );
        }

        return symbol;
    }

    private String resolveCompanyName(
        InstrumentMaster instrument,
        String symbol
    ) {

        String companyName = instrument.name();

        if (companyName == null
                || companyName.isBlank()) {

            return symbol;
        }

        companyName = companyName.trim();

        if (companyName.length() > 150) {

            return companyName.substring(0, 150);
        }

        return companyName;
    }
}