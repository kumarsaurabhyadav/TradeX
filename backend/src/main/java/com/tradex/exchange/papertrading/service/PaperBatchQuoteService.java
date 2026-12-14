package com.tradex.exchange.papertrading.service;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.tradex.exchange.papertrading.model.PaperExecutionQuote;
import com.tradex.exchange.stock.model.Stock;

import lombok.RequiredArgsConstructor;


@Service
@RequiredArgsConstructor
public class PaperBatchQuoteService {

    private final PaperExecutionQuoteResolver quoteResolver;


    public Map<Long, PaperExecutionQuote> getQuotes(
        List<Stock> stocks
    ) {

        return quoteResolver.resolveBatch(stocks);

    }

}
