package com.tradex.exchange.matching.model;

import java.math.BigDecimal;
import java.util.List;

public record MatchingResult(

    Long incomingOrderId,

    long requestedQuantity,

    long executedQuantity,

    long remainingQuantity,

    BigDecimal totalTradeValue,

    List<MatchResult> matches

) {

    public MatchingResult {

        matches = List.copyOf(matches);
    }

    public boolean isFullyMatched() {

        return remainingQuantity == 0;
    }

    public boolean isPartiallyMatched() {

        return executedQuantity > 0 &&
               remainingQuantity > 0;
    }

    public boolean hasMatches() {

        return !matches.isEmpty();
    }

    public int totalTrades() {

        return matches.size();
    }
}