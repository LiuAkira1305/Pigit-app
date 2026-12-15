package com.pigit.ledger.application;

import com.pigit.identity.IdentityApi;
import com.pigit.ledger.DraftAwaitingConfirmation;
import com.pigit.ledger.LedgerApi.PendingCounterSaleDraft;
import com.pigit.ledger.domain.DraftEntry;
import com.pigit.ledger.domain.TransactionType;
import com.pigit.ledger.infrastructure.DraftLedgerJpaRepository;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import com.pigit.shared.time.BusinessClock;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;

@Service
public class CounterSaleDraftLedgerService {

    private final DraftLedgerJpaRepository draftRepository;
    private final IdentityApi identityApi;
    private final BusinessClock clock;
    private final ApplicationEventPublisher events;

    public CounterSaleDraftLedgerService(
            DraftLedgerJpaRepository draftRepository,
            IdentityApi identityApi,
            BusinessClock clock,
            ApplicationEventPublisher events
    ) {
        this.draftRepository = draftRepository;
        this.identityApi = identityApi;
        this.clock = clock;
        this.events = events;
    }

    @Transactional
    public Long create(Long actorUserId, Long customerId, long amount, String note, String ip) {
        DraftEntry draft = DraftEntry.createPendingCounterSale(
                actorUserId,
                customerId,
                amount,
                note,
                clock.today(),
                clock.now()
        );
        draft = draftRepository.saveAndFlush(draft);
        events.publishEvent(new DraftAwaitingConfirmation(
                draft.getDraftId(),
                customerId,
                TransactionType.DEBT.name(),
                amount
        ));
        identityApi.audit(
                actorUserId,
                "CREATE_COUNTER_SALE_DRAFT",
                "draft_ledgers",
                draft.getDraftId(),
                null,
                Map.of("customerId", customerId, "amount", amount, "draftKind", "COUNTER_SALE"),
                ip
        );
        return draft.getDraftId();
    }

    @Transactional(readOnly = true)
    public Optional<PendingCounterSaleDraft> findPending(long draftId) {
        return draftRepository.findById(draftId)
                .filter(DraftEntry::isCounterSale)
                .filter(d -> d.getStatus().isPending())
                .map(this::toPending);
    }

    /**
     * Row-lock the draft before sales deducts stock / posts ledgers (same TX as confirm).
     */
    @Transactional
    public PendingCounterSaleDraft claimPending(long draftId) {
        DraftEntry draft = draftRepository.findByIdForUpdate(draftId)
                .orElseThrow(() -> BusinessException.notFound(
                        "Không tìm thấy phiếu nháp bán tại quầy #" + draftId));
        if (!draft.isCounterSale()) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                    "Phiếu #" + draftId + " không phải nháp bán tại quầy.");
        }
        if (!draft.getStatus().isPending()) {
            throw BusinessException.conflict(ErrorCode.DRAFT_ALREADY_PROCESSED,
                    "Phiếu nháp #" + draftId + " đã được xử lý.");
        }
        return toPending(draft);
    }

    private PendingCounterSaleDraft toPending(DraftEntry d) {
        return new PendingCounterSaleDraft(
                d.getDraftId(),
                d.getCustomerId(),
                d.getAmount(),
                d.getNote(),
                d.getStatus().name(),
                true
        );
    }

    @Transactional
    public void markConfirmed(Long adminId, long draftId) {
        DraftEntry draft = draftRepository.findByIdForUpdate(draftId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy phiếu nháp #" + draftId));
        if (!draft.isCounterSale()) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                    "Phiếu #" + draftId + " không phải nháp bán tại quầy.");
        }
        if (!draft.getStatus().isPending()) {
            throw BusinessException.conflict(ErrorCode.DRAFT_ALREADY_PROCESSED,
                    "Phiếu nháp #" + draftId + " đã được xử lý.");
        }
        draft.confirm(adminId, clock.now());
        draftRepository.save(draft);
        identityApi.audit(adminId, "CONFIRM_COUNTER_SALE_DRAFT", "draft_ledgers", draftId, "");
    }
}
