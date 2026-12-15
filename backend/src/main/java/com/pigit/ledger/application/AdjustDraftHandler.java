package com.pigit.ledger.application;

import com.pigit.identity.IdentityApi;
import com.pigit.ledger.domain.DraftEntry;
import com.pigit.ledger.domain.LedgerAuditAction;
import com.pigit.ledger.domain.LedgerAuditLog;
import com.pigit.ledger.infrastructure.DraftLedgerJpaRepository;
import com.pigit.ledger.infrastructure.LedgerAuditLogJpaRepository;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import com.pigit.shared.time.BusinessClock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

@Service
public class AdjustDraftHandler {

    private final DraftLedgerJpaRepository draftRepository;
    private final LedgerPostingService ledgerPostingService;
    private final LedgerAuditLogJpaRepository auditLogRepository;
    private final IdentityApi identityApi;
    private final BusinessClock clock;

    public AdjustDraftHandler(
            DraftLedgerJpaRepository draftRepository,
            LedgerPostingService ledgerPostingService,
            LedgerAuditLogJpaRepository auditLogRepository,
            IdentityApi identityApi,
            BusinessClock clock
    ) {
        this.draftRepository = draftRepository;
        this.ledgerPostingService = ledgerPostingService;
        this.auditLogRepository = auditLogRepository;
        this.identityApi = identityApi;
        this.clock = clock;
    }

    @Transactional
    public Long handle(Long adminId, long draftId, long newAmount, String adjustNote, String ip) {
        DraftEntry draft = draftRepository.findByIdForUpdate(draftId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy phiếu nháp #" + draftId));
        if (draft.isCounterSale()) {
            throw BusinessException.conflict(ErrorCode.CONFLICT,
                    "Không thể chỉnh tiền phiếu bán tại quầy. Hãy duyệt hoặc hủy phiếu.");
        }

        Instant now = clock.now();
        long oldAmount = draft.getAmount();
        draft.adjust(adminId, newAmount, now);
        draftRepository.save(draft);

        String combinedNote = (draft.getNote() != null && !draft.getNote().isBlank() ? draft.getNote() + " · " : "")
                + "Chỉnh lại: " + adjustNote;
        Long ledgerId = ledgerPostingService.postDraftApproved(
                draft.getCustomerId(),
                draft.getTransactionType(),
                newAmount,
                draftId,
                combinedNote,
                adminId
        );
        auditLogRepository.save(LedgerAuditLog.forDraftAction(
                draftId, ledgerId, adminId, LedgerAuditAction.ADJUST,
                oldAmount, newAmount, adjustNote, now
        ));
        identityApi.audit(
                adminId,
                "ADJUST_DRAFT",
                "draft_ledgers",
                draftId,
                Map.of("amount", oldAmount),
                Map.of("amount", newAmount, "ledgerId", ledgerId),
                ip
        );
        return ledgerId;
    }
}
