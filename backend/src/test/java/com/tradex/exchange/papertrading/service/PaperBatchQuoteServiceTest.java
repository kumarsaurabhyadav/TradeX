package com.tradex.exchange.papertrading.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.tradex.exchange.papertrading.model.PaperExecutionQuote;
import com.tradex.exchange.stock.model.Stock;


class PaperBatchQuoteServiceTest {

    @Test
    void delegatesToUnifiedQuoteResolver() {

        PaperExecutionQuoteResolver resolver =
            mock(PaperExecutionQuoteResolver.class);

        PaperBatchQuoteService service =
            new PaperBatchQuoteService(resolver);

        Stock stock = mock(Stock.class);

        PaperExecutionQuote quote =
            mock(PaperExecutionQuote.class);

        Map<Long, PaperExecutionQuote> expected =
            Map.of(1L, quote);

        when(resolver.resolveBatch(
            List.of(stock)
        )).thenReturn(expected);

        assertEquals(
            expected,
            service.getQuotes(List.of(stock))
        );

        verify(resolver).resolveBatch(
            List.of(stock)
        );

    }

}
