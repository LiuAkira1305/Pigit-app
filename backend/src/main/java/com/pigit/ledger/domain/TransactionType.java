package com.pigit.ledger.domain;

import java.util.Locale;

public enum TransactionType {
    DEBT,
    PAYMENT;

    public static TransactionType from(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Loại giao dịch không được để trống.");
        }
        try {
            return TransactionType.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Loại giao dịch không hợp lệ (chỉ hỗ trợ DEBT hoặc PAYMENT): " + value);
        }
    }
}
