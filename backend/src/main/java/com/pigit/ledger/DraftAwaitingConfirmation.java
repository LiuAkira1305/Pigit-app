package com.pigit.ledger;

/**
 * Published when a draft ledger entry is created and awaits admin confirmation.
 */
public record DraftAwaitingConfirmation(
        Long draftId,
        Long customerId,
        String transactionType,
        long amount
) {
}
