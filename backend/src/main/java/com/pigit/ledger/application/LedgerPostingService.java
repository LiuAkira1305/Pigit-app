package com.pigit.ledger.application;

import com.pigit.ledger.LedgerEntryPosted;
import com.pigit.ledger.infrastructure.MainLedgerRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * Sole writer for {@code main_ledgers} rows in the ledger module.
 */
@Service
public class LedgerPostingService {

    private final MainLedgerRepository mainLedgerRepository;
    private final ApplicationEventPublisher events;

    public LedgerPostingService(MainLedgerRepository mainLedgerRepository, ApplicationEventPublisher events) {
        this.mainLedgerRepository = mainLedgerRepository;
        this.events = events;
    }

    public Long postDeliveryDebt(Long customerId, Long orderId, long amount, String note) {
        return publish(customerId, "DEBT", amount, "DELIVERY_SUCCESS", null, orderId, null, note, null, LocalDate.now());
    }

    public Long postDeliveryMismatchManual(Long customerId, Long orderId, long amount, String note, Long adminId) {
        return publish(customerId, "DEBT", amount, "DELIVERY_MISMATCH_MANUAL", null, orderId, null, note, adminId, LocalDate.now());
    }

    public Long postDraftApproved(Long customerId, String transactionType, long amount, Long draftId, String note, Long adminId) {
        return publish(customerId, transactionType, amount, "DRAFT_APPROVED", draftId, null, null, note, adminId, LocalDate.now());
    }

    public Long postAdminAdjustment(
            Long customerId,
            String transactionType,
            long amount,
            Long adjustsLedgerId,
            String note,
            Long adminId
    ) {
        return publish(customerId, transactionType, amount, "ADMIN_ADJUSTMENT", null, null, adjustsLedgerId, note, adminId,
                LocalDate.now());
    }

    public Long postAdminDirectPayment(Long customerId, long amount, String note, Long adminId) {
        return publish(customerId, "PAYMENT", amount, "ADMIN_DIRECT", null, null, null, note, adminId, LocalDate.now());
    }

    private Long publish(
            Long customerId,
            String transactionType,
            long amount,
            String sourceType,
            Long draftId,
            Long orderId,
            Long adjustsLedgerId,
            String note,
            Long createdBy,
            LocalDate transactionDate
    ) {
        Long ledgerId = mainLedgerRepository.insert(
                customerId, transactionType, amount, sourceType, draftId, orderId, adjustsLedgerId, note, createdBy,
                transactionDate
        );
        events.publishEvent(new LedgerEntryPosted(customerId, ledgerId, amount, sourceType));
        return ledgerId;
    }
}