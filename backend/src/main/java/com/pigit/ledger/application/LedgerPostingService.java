package com.pigit.ledger.application;

import com.pigit.ledger.LedgerEntryPosted;
import com.pigit.ledger.domain.LedgerEntry;
import com.pigit.ledger.domain.TransactionType;
import com.pigit.ledger.infrastructure.MainLedgerWriteRepository;
import com.pigit.shared.time.BusinessClock;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

/**
 * Sole writer for {@code main_ledgers} rows in the entire application (Constraint C1).
 * Verified at build time by {@code LedgerPostingArchTest}.
 */
@Service
public class LedgerPostingService {

    private final MainLedgerWriteRepository mainLedgerWriteRepository;
    private final ApplicationEventPublisher events;
    private final BusinessClock clock;

    public LedgerPostingService(
            MainLedgerWriteRepository mainLedgerWriteRepository,
            ApplicationEventPublisher events,
            BusinessClock clock
    ) {
        this.mainLedgerWriteRepository = mainLedgerWriteRepository;
        this.events = events;
        this.clock = clock;
    }

    public Long postDeliveryDebt(Long customerId, Long orderId, long amount, String note) {
        LedgerEntry entry = LedgerEntry.fromDeliverySuccess(
                customerId, orderId, amount, note, clock.today(), clock.now()
        );
        return saveAndPublish(entry);
    }

    public Long postDeliveryMismatchManual(Long customerId, Long orderId, long amount, String note, Long adminId) {
        LedgerEntry entry = LedgerEntry.fromDeliveryMismatchManual(
                customerId, orderId, amount, note, adminId, clock.today(), clock.now()
        );
        return saveAndPublish(entry);
    }

    public Long postDraftApproved(
            Long customerId,
            TransactionType transactionType,
            long amount,
            Long draftId,
            String note,
            Long adminId
    ) {
        LedgerEntry entry = LedgerEntry.fromDraftApproved(
                customerId, transactionType, amount, draftId, note, adminId, clock.today(), clock.now()
        );
        return saveAndPublish(entry);
    }

    public Long postAdminAdjustment(
            Long customerId,
            TransactionType transactionType,
            long amount,
            Long adjustsLedgerId,
            String note,
            Long adminId
    ) {
        LedgerEntry entry = LedgerEntry.fromAdminAdjustment(
                customerId, transactionType, amount, adjustsLedgerId, note, adminId, clock.today(), clock.now()
        );
        return saveAndPublish(entry);
    }

    public Long postAdminDirectPayment(Long customerId, long amount, String note, Long adminId) {
        LedgerEntry entry = LedgerEntry.fromAdminDirect(
                customerId, TransactionType.PAYMENT, amount, note, adminId, clock.today(), clock.now()
        );
        return saveAndPublish(entry);
    }

    public Long postAdminDirectDebt(Long customerId, long amount, String note, Long adminId) {
        LedgerEntry entry = LedgerEntry.fromAdminDirect(
                customerId, TransactionType.DEBT, amount, note, adminId, clock.today(), clock.now()
        );
        return saveAndPublish(entry);
    }

    private Long saveAndPublish(LedgerEntry entry) {
        LedgerEntry saved = mainLedgerWriteRepository.saveAndFlush(entry);
        events.publishEvent(new LedgerEntryPosted(
                saved.getCustomerId(),
                saved.getLedgerId(),
                saved.getAmount(),
                saved.getSourceType().name()
        ));
        return saved.getLedgerId();
    }
}
