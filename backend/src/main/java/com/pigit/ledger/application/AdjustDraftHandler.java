package com.pigit.ledger.application;

import com.pigit.identity.IdentityApi;
import com.pigit.ledger.domain.DraftStatus;
import com.pigit.ledger.infrastructure.DraftLedgerRepository;
import com.pigit.ledger.infrastructure.LedgerAuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class AdjustDraftHandler {

    private final DraftLedgerRepository draftLedgerRepository;
    private final LedgerPostingService ledgerPostingService;
    private final LedgerAuditLogRepository auditLogRepository;
    private final IdentityApi identityApi;

    public AdjustDraftHandler(
            DraftLedgerRepository draftLedgerRepository,
            LedgerPostingService ledgerPostingService,
            LedgerAuditLogRepository auditLogRepository,
            IdentityApi identityApi
    ) {
        this.draftLedgerRepository = draftLedgerRepository;
        this.ledgerPostingService = ledgerPostingService;
        this.auditLogRepository = auditLogRepository;
        this.identityApi = identityApi;
    }

    @Transactional
    public Long handle(Long adminId, long draftId, long newAmount, String adjustNote, String ip) {
        if (newAmount <= 0) {
            throw new IllegalArgumentException("Số tiền chốt sổ phải lớn hơn 0.");
        }
        Map<String, Object> draft = draftLedgerRepository.requirePending(draftId);
        Long customerId = ((Number) draft.get("customer_id")).longValue();
        String txType = (String) draft.get("transaction_type");
        Long oldAmount = ((Number) draft.get("amount")).longValue();

        draftLedgerRepository.markProcessed(draftId, DraftStatus.ADJUSTED, adminId, null);
        String combinedNote = (draft.get("note") != null ? draft.get("note") + " · " : "") + "Chỉnh lại: " + adjustNote;
        Long ledgerId = ledgerPostingService.postDraftApproved(customerId, txType, newAmount, draftId, combinedNote, adminId);
        auditLogRepository.logDraftAction(draftId, ledgerId, adminId, "ADJUST", oldAmount, newAmount, adjustNote);
        identityApi.audit(adminId, "ADJUST_DRAFT", "draft_ledgers", draftId, ip);
        return ledgerId;
    }
}