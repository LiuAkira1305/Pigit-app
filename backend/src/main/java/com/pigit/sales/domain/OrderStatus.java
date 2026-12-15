package com.pigit.sales.domain;

public enum OrderStatus {
    AWAITING_CONFIRMATION,
    PENDING,
    DELIVERING,
    DELIVERED,
    MISMATCH_QTY,
    FAILED,
    CANCELLED
}
