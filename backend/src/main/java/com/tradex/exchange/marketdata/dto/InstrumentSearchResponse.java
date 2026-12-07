package com.tradex.exchange.marketdata.dto;

import java.time.Instant;
import java.util.List;

import com.tradex.exchange.marketdata.model.InstrumentMaster;

public record InstrumentSearchResponse(

    List<InstrumentMaster> instruments,

    String search,

    int page,

    int size,

    long totalElements,

    int totalPages,

    boolean first,

    boolean last,

    boolean hasNext,

    boolean hasPrevious,

    Instant refreshedAt

) {

    public InstrumentSearchResponse {

        instruments = List.copyOf(instruments);
    }
}