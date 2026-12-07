package com.pigit.ledger;

public interface LedgerApi {

    Long postDeliveryDebt(Long customerId, Long orderId, long amount, String note);

    Long postDeliveryMismatchManual(Long customerId, Long orderId, long amount, String note, Long adminId);

    Long postDraftApproved(Long customerId, String transactionType, long amount, Long draftId, String note, Long adminId);

    boolean hasLedgerForOrder(Long orderId);

    Long postManualDeliveryMismatch(Long customerId, Long orderId, long amount, String note, Long adminId);
}