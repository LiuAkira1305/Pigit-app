package com.pigit.ledger.application;

import com.pigit.identity.IdentityApi;
import com.pigit.ledger.infrastructure.LedgerAuditLogRepository;
import com.pigit.ledger.infrastructure.MainLedgerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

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
        List<Map<String, Object>> orig = mainLedgerRepository.findById(targetLedgerId);
        if (orig.isEmpty()) {
            throw new IllegalArgumentException("Không tìm thấy bút toán gốc #" + targetLedgerId);
        }
        Long customerId = ((Number) orig.get(0).get("customer_id")).longValue();
        Long origAmount = ((Number) orig.get(0).get("amount")).longValue();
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