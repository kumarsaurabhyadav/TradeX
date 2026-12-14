package com.tradex.exchange.papertrading.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import com.tradex.exchange.papertrading.model.PaperExecutionQuote;
import com.tradex.exchange.stock.model.Stock;


class PaperMarketQuoteServiceTest {

    @Test
    void delegatesToUnifiedQuoteResolver() {

        PaperExecutionQuoteResolver resolver =
            mock(PaperExecutionQuoteResolver.class);

        PaperOrderValidationService validationService =
            mock(PaperOrderValidationService.class);

        PaperMarketQuoteService service =
            new PaperMarketQuoteService(
                resolver,
                validationService
            );

        Stock stock = mock(Stock.class);

        PaperExecutionQuote quote =
            mock(PaperExecutionQuote.class);

        when(resolver.resolve(stock))
            .thenReturn(quote);

        assertEquals(
            quote,
            service.getExecutionQuote(stock)
        );

        verify(validationService)
            .validateInstrument(stock);

        verify(resolver).resolve(stock);

    }

}
