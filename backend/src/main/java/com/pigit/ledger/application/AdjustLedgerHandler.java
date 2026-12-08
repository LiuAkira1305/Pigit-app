package com.pigit.ledger.application;

import com.pigit.identity.IdentityApi;
import com.pigit.ledger.infrastructure.LedgerAuditLogRepository;
import com.pigit.ledger.infrastructure.MainLedgerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdjustLedgerHandler {

    private final MainLedgerRepository mainLedgerRepository;
    private final LedgerPostingService ledgerPostingService;
    private final LedgerAuditLogRepository auditLogRepository;
    private final IdentityApi identityApi;

    public AdjustLedgerHandler(
            MainLedgerRepository mainLedgerRepository,
            LedgerPostingService ledgerPostingService,
            LedgerAuditLogRepository auditLogRepository,
            IdentityApi identityApi
    ) {
        this.mainLedgerRepository = mainLedgerRepository;
        this.ledgerPostingService = ledgerPostingService;
        this.auditLogRepository = auditLogRepository;
        this.identityApi = identityApi;
    }

    @Transactional
    public Long handle(Long adminId, long targetLedgerId, long signedAmount, String note, String ip) {
        if (signedAmount == 0) {
            throw new IllegalArgumentException("Số tiền điều chỉnh phải khác 0.");
        }
        MainLedgerRepository.MainLedgerLookup orig = mainLedgerRepository.findLookupById(targetLedgerId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy bút toán gốc #" + targetLedgerId));
        Long customerId = orig.customerId();
        Long origAmount = orig.amount();
        String txType = signedAmount > 0 ? "DEBT" : "PAYMENT";
        long absAmount = Math.abs(signedAmount);

        Long newLedgerId = ledgerPostingService.postAdminAdjustment(
                customerId, txType, absAmount, targetLedgerId, note, adminId
        );
        auditLogRepository.logLedgerAction(newLedgerId, adminId, "LEDGER_ADJUSTMENT", origAmount, absAmount, note);
        identityApi.audit(adminId, "LEDGER_ADJUSTMENT", "main_ledgers", newLedgerId, ip);
        return newLedgerId;
    }
}
