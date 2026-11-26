package com.tradex.exchange.realtime.event;

import java.util.Set;

public record ExchangeUpdateEvent(

    Long stockId,

    Set<Long> affectedUserIds,

    Set<Long> affectedOrderIds,

    boolean tradeExecuted

) {

    public ExchangeUpdateEvent {

        affectedUserIds =
            Set.copyOf(affectedUserIds);

        affectedOrderIds =
            Set.copyOf(affectedOrderIds);
    }
}