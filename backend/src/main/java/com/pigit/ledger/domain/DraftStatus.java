package com.pigit.ledger.domain;

public enum DraftStatus {
    PENDING,
    CONFIRMED,
    ADJUSTED,
    CANCELLED;

    public boolean isPending() {
        return this == PENDING;
    }

    public boolean isTerminal() {
        return this == CONFIRMED || this == ADJUSTED || this == CANCELLED;
    }

    public static DraftStatus fromDb(String value) {
        return DraftStatus.valueOf(value);
    }
}