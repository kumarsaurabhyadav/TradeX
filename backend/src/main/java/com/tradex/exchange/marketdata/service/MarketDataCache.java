package com.tradex.exchange.marketdata.service;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.stereotype.Service;

import com.tradex.exchange.marketdata.model.MarketTick;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MarketDataCache {

    private final MarketDataPublisher marketDataPublisher;

    private final Map<String, MarketTick> latestTicks =
        new ConcurrentHashMap<>();


    public void update(MarketTick tick) {

        String key = createKey(

            tick.exchange(),

            tick.symbolToken()
        );

        AtomicBoolean updated =
            new AtomicBoolean(false);

        latestTicks.compute(key, (k, existing) -> {

            if (
                existing == null ||

                tick.exchangeTimestamp().isAfter(
                    existing.exchangeTimestamp()
                ) ||

                (
                    tick.exchangeTimestamp().equals(
                        existing.exchangeTimestamp()
                    ) &&

                    tick.receivedAt().isAfter(
                        existing.receivedAt()
                    )
                )
            ) {

                updated.set(true);

                return tick;
            }

            return existing;
        });

        if (updated.get()) {

            marketDataPublisher.publishTick(tick);
        }
    }


    public Optional<MarketTick> get(

        String exchange,

        String symbolToken

    ) {

        return Optional.ofNullable(

            latestTicks.get(

                createKey(exchange, symbolToken)
            )
        );
    }


    public Map<String, MarketTick> getAll() {

        return Map.copyOf(latestTicks);
    }


    public int size() {

        return latestTicks.size();
    }

    public void remove(
    String exchange,
    String symbolToken
) {

    latestTicks.remove(
        createKey(exchange, symbolToken)
    );
}


    public void clear() {

        latestTicks.clear();
    }


    private String createKey(

        String exchange,

        String symbolToken

    ) {

        return exchange + ":" + symbolToken;
    }
}