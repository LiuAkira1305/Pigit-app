package com.pigit.ledger;

public record LedgerEntryPosted(Long customerId, Long ledgerId, long amount, String sourceType) {
}