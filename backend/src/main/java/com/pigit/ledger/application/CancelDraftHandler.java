package com.pigit.ledger.application;

import com.pigit.identity.IdentityApi;
import com.pigit.ledger.domain.DraftEntry;
import com.pigit.ledger.domain.LedgerAuditLog;
import com.pigit.ledger.infrastructure.DraftLedgerJpaRepository;
import com.pigit.ledger.infrastructure.LedgerAuditLogJpaRepository;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.time.BusinessClock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

@Service
public class CancelDraftHandler {

    private final DraftLedgerJpaRepository draftRepository;
    private final LedgerAuditLogJpaRepository auditLogRepository;
    private final IdentityApi identityApi;
    private final BusinessClock clock;

    public CancelDraftHandler(
            DraftLedgerJpaRepository draftRepository,
            LedgerAuditLogJpaRepository auditLogRepository,
            IdentityApi identityApi,
            BusinessClock clock
    ) {
        this.draftRepository = draftRepository;
        this.auditLogRepository = auditLogRepository;
        this.identityApi = identityApi;
        this.clock = clock;
    }

    @Transactional
    public void handle(Long adminId, long draftId, String reason, String ip) {
        DraftEntry draft = draftRepository.findByIdForUpdate(draftId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy phiếu nháp #" + draftId));

        Instant now = clock.now();
        long oldAmount = draft.getAmount();
        draft.cancel(adminId, reason, now);
        draftRepository.save(draft);

        auditLogRepository.save(LedgerAuditLog.forCancelDraft(draftId, adminId, oldAmount, draft.getCancelReason(), now));
        identityApi.audit(
                adminId,
                "CANCEL_DRAFT",
                "draft_ledgers",
                draftId,
                Map.of("status", "PENDING", "amount", oldAmount),
                Map.of("status", "CANCELLED", "reason", draft.getCancelReason()),
                ip
        );
    }
}
