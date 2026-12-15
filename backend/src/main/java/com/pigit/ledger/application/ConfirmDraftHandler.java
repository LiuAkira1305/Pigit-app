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

@Service
public class ConfirmDraftHandler {

    private final DraftLedgerJpaRepository draftRepository;
    private final LedgerPostingService ledgerPostingService;
    private final LedgerAuditLogJpaRepository auditLogRepository;
    private final IdentityApi identityApi;
    private final BusinessClock clock;

    public ConfirmDraftHandler(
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
    public Long handle(Long adminId, long draftId, String ip) {
        DraftEntry draft = draftRepository.findByIdForUpdate(draftId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy phiếu nháp #" + draftId));

        if (draft.isCounterSale()) {
            throw BusinessException.conflict(ErrorCode.CONFLICT,
                    "Phiếu #DN-" + draftId + " là bán tại quầy chờ duyệt. Dùng nút Duyệt bán tại quầy (trừ kho + DEBT/PAYMENT).");
        }

        Instant now = clock.now();
        draft.confirm(adminId, now);
        draftRepository.save(draft);

        Long ledgerId = ledgerPostingService.postDraftApproved(
                draft.getCustomerId(),
                draft.getTransactionType(),
                draft.getAmount(),
                draftId,
                draft.getNote(),
                adminId
        );
        auditLogRepository.save(LedgerAuditLog.forDraftAction(
                draftId, ledgerId, adminId, LedgerAuditAction.CONFIRM,
                draft.getAmount(), draft.getAmount(), "Duyệt phiếu nháp vào Sổ chính", now
        ));
        identityApi.audit(adminId, "CONFIRM_DRAFT", "draft_ledgers", draftId, ip);
        return ledgerId;
    }
}
