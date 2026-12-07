package com.pigit.ledger.application;

import com.pigit.identity.IdentityApi;
import com.pigit.ledger.domain.DraftStatus;
import com.pigit.ledger.infrastructure.DraftLedgerRepository;
import com.pigit.ledger.infrastructure.LedgerAuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class CancelDraftHandler {

    private final DraftLedgerRepository draftLedgerRepository;
    private final LedgerAuditLogRepository auditLogRepository;
    private final IdentityApi identityApi;

    public CancelDraftHandler(
            DraftLedgerRepository draftLedgerRepository,
            LedgerAuditLogRepository auditLogRepository,
            IdentityApi identityApi
    ) {
        this.draftLedgerRepository = draftLedgerRepository;
        this.auditLogRepository = auditLogRepository;
        this.identityApi = identityApi;
    }

    @Transactional
    public void handle(Long adminId, long draftId, String reason, String ip) {
        Map<String, Object> draft = draftLedgerRepository.requirePending(draftId);
        Long oldAmount = ((Number) draft.get("amount")).longValue();
        draftLedgerRepository.markProcessed(draftId, DraftStatus.CANCELLED, adminId, reason);
        auditLogRepository.logCancelDraft(draftId, adminId, oldAmount, reason);
        identityApi.audit(adminId, "CANCEL_DRAFT", "draft_ledgers", draftId, ip);
    }
}