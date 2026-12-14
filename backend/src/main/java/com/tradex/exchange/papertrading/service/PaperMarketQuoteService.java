package com.tradex.exchange.papertrading.service;

import org.springframework.stereotype.Service;

import com.tradex.exchange.papertrading.model.PaperExecutionQuote;
import com.tradex.exchange.stock.model.Stock;

import lombok.RequiredArgsConstructor;


@Service
@RequiredArgsConstructor
public class PaperMarketQuoteService {

    private final PaperExecutionQuoteResolver quoteResolver;

    private final PaperOrderValidationService validationService;


    public PaperExecutionQuote getExecutionQuote(Stock stock) {

        validationService.validateInstrument(stock);

        return quoteResolver.resolve(stock);

    }

}
