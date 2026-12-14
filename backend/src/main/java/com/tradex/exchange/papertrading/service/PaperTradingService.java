package com.tradex.exchange.papertrading.service;

import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.papertrading.dto.PaperOrderResponse;
import com.tradex.exchange.papertrading.dto.PlacePaperOrderRequest;
import com.tradex.exchange.papertrading.model.PaperExecutionQuote;
import com.tradex.exchange.papertrading.model.PaperOrder;
import com.tradex.exchange.papertrading.model.PaperOrderType;
import com.tradex.exchange.papertrading.repository.PaperOrderRepository;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.repository.StockRepository;
import com.tradex.exchange.stock.service.MarketInstrumentRegistrationService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaperTradingService {

    private final PaperOrderRepository orderRepository;

    private final StockRepository stockRepository;

    private final MarketInstrumentRegistrationService registrationService;

    private final PaperOrderValidationService validationService;

    private final PaperMarketQuoteService marketQuoteService;

    private final PaperOrderPlacementService placementService;

    private final PaperAccountAccessService accountAccessService;


    public PaperOrderResponse placeOrder(

        Long userId,

        PlacePaperOrderRequest request

    ) {

        validationService.validateRequest(request);

        accountAccessService.requireActiveTrader(userId);

        String symbol = validationService.normalizeSymbol(
            request.symbol()
        );


        // Check retries before requesting market data.

        Optional<PaperOrder> existingOrder =
            orderRepository.findByUserIdAndClientOrderId(

                userId,

                request.clientOrderId()
            );


        if (existingOrder.isPresent()) {

            PaperOrder existing = existingOrder.get();


            Stock existingStock = stockRepository
                .findById(existing.getStockId())
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order instrument not found"
                    )
                );


            if (!existingStock.getSymbol().equals(symbol)) {

                throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "Client order ID already belongs to a different order"
                );
            }


            placementService.validateExistingOrder(

                existing,

                existingStock.getId(),

                request
            );


            return PaperOrderResponse.from(

                existing,

                existingStock.getSymbol()
            );
        }


        Stock stock =
            registrationService.registerOrGet(symbol);


        validationService.validateInstrument(stock);


        PaperExecutionQuote quote = null;


        if (request.orderType() == PaperOrderType.MARKET) {

            quote = marketQuoteService.getExecutionQuote(stock);
        }


        PaperOrder order = placementService.placeOrder(

            userId,

            stock.getId(),

            request,

            quote
        );


        return PaperOrderResponse.from(

            order,

            stock.getSymbol()
        );
    }
}