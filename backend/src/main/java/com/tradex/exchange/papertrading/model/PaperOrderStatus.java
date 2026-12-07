package com.tradex.exchange.papertrading.model;

public enum PaperOrderStatus {

    PENDING,
    OPEN,
    FILLED,
    CANCELLED,
    REJECTED;

    public boolean isTerminal() {

        return this == FILLED
            || this == CANCELLED
            || this == REJECTED;
    }

    public boolean isActive() {

        return this == PENDING
            || this == OPEN;
    }
}