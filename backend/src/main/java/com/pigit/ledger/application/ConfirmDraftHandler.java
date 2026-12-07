package com.pigit.ledger.application;

import com.pigit.identity.IdentityApi;
import com.pigit.ledger.domain.DraftStatus;
import com.pigit.ledger.infrastructure.DraftLedgerRepository;
import com.pigit.ledger.infrastructure.LedgerAuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class ConfirmDraftHandler {

    private final DraftLedgerRepository draftLedgerRepository;
    private final LedgerPostingService ledgerPostingService;
    private final LedgerAuditLogRepository auditLogRepository;
    private final IdentityApi identityApi;

    public ConfirmDraftHandler(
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
    public Long handle(Long adminId, long draftId, String ip) {
        Map<String, Object> draft = draftLedgerRepository.requirePending(draftId);
        Long customerId = ((Number) draft.get("customer_id")).longValue();
        String txType = (String) draft.get("transaction_type");
        Long amount = ((Number) draft.get("amount")).longValue();
        String note = (String) draft.get("note");

        draftLedgerRepository.markProcessed(draftId, DraftStatus.CONFIRMED, adminId, null);
        Long ledgerId = ledgerPostingService.postDraftApproved(customerId, txType, amount, draftId, note, adminId);
        auditLogRepository.logDraftAction(draftId, ledgerId, adminId, "CONFIRM", amount, amount, "Duyệt phiếu nháp vào Sổ chính");
        identityApi.audit(adminId, "CONFIRM_DRAFT", "draft_ledgers", draftId, ip);
        return ledgerId;
    }
}