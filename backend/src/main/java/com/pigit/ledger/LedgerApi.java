package com.pigit.ledger;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface LedgerApi {

    record CustomerBalance(Long customerId, long currentDebt, long totalPaid) {
    }

    record LedgerHistoryEntry(
            Long ledgerId,
            Long customerId,
            String transactionType,
            long amount,
            String note,
            LocalDate transactionDate,
            Long createdBy
    ) {
    }

    Long postDeliveryDebt(Long customerId, Long orderId, long amount, String note);

    Long postDeliveryMismatchManual(Long customerId, Long orderId, long amount, String note, Long adminId);

    /** Admin/counter cash collection — Main Ledger PAYMENT (ADMIN_DIRECT). */
    Long postAdminDirectPayment(Long customerId, long amount, String note, Long adminId);

    /**
     * Create PENDING COUNTER_SALE draft (DEBT = full sale amount). Items/cash stored by sales module.
     */
    Long createCounterSaleDraft(Long actorUserId, Long customerId, long amount, String note, String ip);

    record PendingCounterSaleDraft(
            Long draftId,
            Long customerId,
            long amount,
            String note,
            String status,
            boolean counterSale
    ) {
    }

    Optional<PendingCounterSaleDraft> findPendingCounterSaleDraft(long draftId);

    /**
     * Lock PENDING COUNTER_SALE draft with FOR UPDATE before stock/ledger side-effects.
     * Prevents double-confirm races that would deduct stock twice.
     */
    PendingCounterSaleDraft claimPendingCounterSaleDraft(long draftId);

    /** Mark COUNTER_SALE draft CONFIRMED without posting DRAFT_APPROVED (sales posts DELIVERY_SUCCESS + PAYMENT). */
    void markCounterSaleDraftConfirmed(Long adminId, long draftId);

    Long postDraftApproved(Long customerId, String transactionType, long amount, Long draftId, String note, Long adminId);

    boolean hasLedgerForOrder(Long orderId);

    Long postManualDeliveryMismatch(Long customerId, Long orderId, long amount, String note, Long adminId);

    Optional<CustomerBalance> getCustomerBalance(Long customerId);

    Map<Long, CustomerBalance> getBalancesForCustomers(Collection<Long> customerIds);

    List<LedgerHistoryEntry> listCustomerLedgerHistory(Long customerId);

    List<LedgerHistoryEntry> listCustomerRepayments(Long customerId);

    long sumDebtPurchases(Long customerId);

    long sumTotalDebt();

    long sumTotalDebit();

    long sumTotalPaidExcludingAdjustments();

    long countAdjustments();
}